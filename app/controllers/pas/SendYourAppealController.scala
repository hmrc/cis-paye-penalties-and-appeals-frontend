/*
 * Copyright 2026 HM Revenue & Customs
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package controllers.pas

import com.google.inject.Inject
import models.Service
import controllers.actions.{DataRequiredAction, DataRetrievalAction, IdentifierActionProvider}
import controllers.routes
import models.requests.DataRequest
import models.{GetAppealablePenaltyRequest, GetAppealablePenaltyResponse, GetPenaltyAllowedRequest, SubmitAppealResponse}
import pages.pas.SendYourAppealPage
import play.api.Logging
import play.api.i18n.{I18nSupport, MessagesApi}
import play.api.mvc.{Action, AnyContent, MessagesControllerComponents, Result}
import repositories.SessionRepository
import services.{CisAppealAPenaltyServiceGuard, CisPayePasService}
import uk.gov.hmrc.play.bootstrap.frontend.controller.FrontendBaseController
import utils.AppealSummaryBuilder
import views.html.pas.SendYourAppealView

import scala.concurrent.{ExecutionContext, Future}

class SendYourAppealController @Inject()(
                                          override val messagesApi: MessagesApi,
                                          sessionRepository: SessionRepository,
                                          identify: IdentifierActionProvider,
                                          getData: DataRetrievalAction,
                                          requireData: DataRequiredAction,
                                          val controllerComponents: MessagesControllerComponents,
                                          cisPayePasService: CisPayePasService,
                                          appealSummaryBuilder: AppealSummaryBuilder,
                                          cisAppealAPenaltyServiceGuard: CisAppealAPenaltyServiceGuard,
                                          view: SendYourAppealView
                                        )(implicit ec: ExecutionContext) extends FrontendBaseController with I18nSupport with Logging {

  def onPageLoad(service: Service, sid: Option[String]): Action[AnyContent] = (identify(service) andThen getData andThen requireData).async {
    implicit request =>
      appealSummaryBuilder.build(service, submitted = false).map {
        case Left(redirect) => redirect
        case Right(summaries) => Ok(view(service, summaries.penaltyDetailsSummaryList, summaries.answersSummaryList))
      } recover {
        case ex =>
          logger.error(s"[SendYourAppealController][onPageLoad] Unexpected failure: ${ex.getMessage}")
          Redirect(routes.JourneyRecoveryController.onPageLoad())
      }
  }

  def onSubmit(service: Service, sid: Option[String]): Action[AnyContent] = (identify(service) andThen getData andThen requireData).async {
    implicit request =>

      val validatedInputs = for {
        penaltyId <- request.userAnswers.penaltyId.toRight("penaltyId not found")
        hmrcOfficeNumberLong <- request.employerReference.hmrcOfficeNumber.toLongOption.toRight("hmrcOfficeNumber could not be converted to Long")
      } yield (penaltyId, hmrcOfficeNumberLong)

      validatedInputs match {
        case Left(error) =>
          logger.error(s"[SendYourAppealController][onSubmit] validation failed: $error")
          Future.successful(Redirect(routes.JourneyRecoveryController.onPageLoad()))
        case Right((penaltyId, hmrcOfficeNumberLong)) =>
          val getAppealablePenaltyRequest = GetAppealablePenaltyRequest(
            penaltyId = penaltyId,
            hmrcOfficeNumber = request.employerReference.hmrcOfficeNumber,
            schemeReferenceNumber = request.employerReference.schemeReferenceNumber
          )

          val getCisPenaltyAccessAllowedRequest = GetPenaltyAllowedRequest(
            hmrcOfficeNumber = hmrcOfficeNumberLong,
            schemeReferenceNumber = request.employerReference.schemeReferenceNumber,
            penaltyId = penaltyId
          )

          (for {
            isCisPenaltyAccessAllowedResp <- cisPayePasService.getCisPenaltyAllowed(getCisPenaltyAccessAllowedRequest)
            getCisAppealablePenaltyResp <- cisPayePasService.getCisAppealablePenalty(getAppealablePenaltyRequest)
            result <- processSubmission(service, sid, penaltyId, isCisPenaltyAccessAllowedResp.allowed, getCisAppealablePenaltyResp)
          } yield result
          ) recover {
            case ex =>
              logger.error(s"[SendYourAppealController][onSubmit] Unexpected failure: ${ex.getMessage}")
              Redirect(routes.JourneyRecoveryController.onPageLoad())
            }
      }
  }

  private def processSubmission(
                               service: Service,
                               sid: Option[String],
                               penaltyId: Long,
                               accessAllowed: Boolean,
                               penaltyDetails: GetAppealablePenaltyResponse
                               )(implicit request: DataRequest[AnyContent]): Future[Result] =
    if(!accessAllowed){
      logger.error(s"[SendYourAppealController][processSubmission] penalty access denied")
      Future.successful(Redirect(routes.JourneyRecoveryController.onPageLoad()))
    } else {
      cisAppealAPenaltyServiceGuard.buildSubmissionRequest(penaltyId, penaltyDetails, request.userAnswers, request.isAgent, Option.when(request.isAgent)(request.employerReference)) match {
        case Left(error) =>
          logger.error(s"[SendYourAppealController][processSubmission] validation failed when building request: ${error.message}")
          Future.successful(Redirect(routes.JourneyRecoveryController.onPageLoad()))
        case Right(submitRequest) =>
          for {
            submissionResponse <- cisPayePasService.submitCisAppeal(submitRequest)
            updatedAnswers <- Future.fromTry(request.userAnswers.set(
              SendYourAppealPage,
              SubmitAppealResponse(submissionResponse.acknowledgementReference, submissionResponse.submissionTimestamp))
            )
            _ <- sessionRepository.set(updatedAnswers)
          } yield {
            Redirect(controllers.pas.routes.CisAppealReceivedController.onPageLoad(service, sid))
          }
      }
    }
}
