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

import config.FrontendAppConfig
import controllers.actions.*
import controllers.routes
import models.{GetAppealablePenaltyRequest, Mode, Service, WhyYouAreAppealing}
import forms.pas.WhyYouAreAppealingFormProvider
import models.requests.DataRequest
import pages.pas.*
import play.api.Logging
import play.api.i18n.{I18nSupport, MessagesApi}
import play.api.mvc.{Action, AnyContent, MessagesControllerComponents, Result}
import repositories.SessionRepository
import services.CisPayePasService
import uk.gov.hmrc.http.HeaderCarrier
import uk.gov.hmrc.play.bootstrap.frontend.controller.FrontendBaseController
import views.html.pas.WhyYouAreAppealingView

import javax.inject.Inject
import scala.util.Success
import scala.concurrent.{ExecutionContext, Future}

class WhyYouAreAppealingController @Inject()(
                                              override val messagesApi: MessagesApi,
                                              sessionRepository: SessionRepository,
                                              identify: IdentifierActionProvider,
                                              getData: DataRetrievalAction,
                                              requireData: DataRequiredAction,
                                              formProvider: WhyYouAreAppealingFormProvider,
                                              cisPayePasService: CisPayePasService,
                                              val controllerComponents: MessagesControllerComponents,
                                              view: WhyYouAreAppealingView
                                            )(implicit ec: ExecutionContext, appConfig: FrontendAppConfig)
  extends FrontendBaseController with I18nSupport with Logging {

  val form = formProvider()

  private def getReasons(service: Service)(implicit request: DataRequest[_], hc: HeaderCarrier
  ): Future[Either[Result, Seq[WhyYouAreAppealing]]] = {

    service match {
      case Service.Cis =>
        Future.successful(Right(appConfig.cisReasons))

      case Service.Paye =>
        request.userAnswers.penaltyId match {
          case None =>
            Future.successful(
              Left(Redirect(controllers.routes.JourneyRecoveryController.onPageLoad()))
            )

          case Some(penaltyId) =>
            val penaltyRequest = GetAppealablePenaltyRequest(
              penaltyId = penaltyId,
              hmrcOfficeNumber = request.employerReference.hmrcOfficeNumber,
              schemeReferenceNumber = request.employerReference.schemeReferenceNumber
            )

            cisPayePasService.getPayeAppealablePenalty(penaltyRequest).map { response =>
              response.penaltyType match {
                case "F" => Right(appConfig.payeFilingReasons)
                case "P" => Right(appConfig.payePaymentReasons)
                case _ => Left(Redirect(routes.JourneyRecoveryController.onPageLoad()))
              }
            }.recover {
              case ex =>
                logger.error(s"[WhyYouAreAppealingController][getReasons] Unexpected failure: ${ex.getMessage}")
                Left(Redirect(routes.JourneyRecoveryController.onPageLoad()))
            }
        }
    }
  }

  private def cisNextPage(
                           value: WhyYouAreAppealing,
                           service: Service,
                           sid: Option[String],
                           mode: Mode
                         ): Result =
    value match {
      case reason if WhyYouAreAppealing.cisExcuseGroup1.contains(reason) =>
        Redirect(controllers.pas.routes.ExcuseEndDateController.onPageLoad(service, sid, mode))

      case reason if WhyYouAreAppealing.cisPayeExcuseGroup3.contains(reason) =>
        Redirect(controllers.pas.routes.ExcuseEndDateKnownController.onPageLoad(service, sid, mode))

      case reason if WhyYouAreAppealing.cisExcuseGroup5.contains(reason) =>
        Redirect(controllers.pas.routes.CisContractorEndDateController.onPageLoad(service, sid, mode))

      case reason if WhyYouAreAppealing.cisExcuseGroup6.contains(reason) =>
        Redirect(controllers.pas.routes.FileReturnDateController.onPageLoad(service, sid, mode))

      case reason if WhyYouAreAppealing.cisExcuseGroup7.contains(reason) =>
        Redirect(controllers.pas.routes.SendYourAppealController.onPageLoad(service, sid))

      case _ =>
        Redirect(controllers.routes.JourneyRecoveryController.onPageLoad())
    }

  private def payeNextPage(
                            value: WhyYouAreAppealing,
                            service: Service,
                            sid: Option[String],
                            mode: Mode
                          ): Result =
    value match {
      case reason if WhyYouAreAppealing.payeExcuseGroup1.contains(reason) =>
        Redirect(controllers.pas.routes.AdditionalDetailsController.onPageLoad(service, sid, mode))

      case reason if WhyYouAreAppealing.payeExcuseGroup2.contains(reason) =>
        Redirect(controllers.pas.routes.ExcuseEndDateController.onPageLoad(service, sid, mode))

      case reason if WhyYouAreAppealing.cisPayeExcuseGroup3.contains(reason) =>
        Redirect(controllers.pas.routes.ExcuseEndDateKnownController.onPageLoad(service, sid, mode))

      case reason if WhyYouAreAppealing.payeExcuseGroup4.contains(reason) =>
        Redirect(controllers.pas.routes.EmployingStopDateController.onPageLoad(sid, mode))

      case _ =>
        Redirect(controllers.routes.JourneyRecoveryController.onPageLoad())
    }

  private def nextPage(
                        value: WhyYouAreAppealing,
                        service: Service,
                        sid: Option[String],
                        mode: Mode
                      ): Result =
    service match {
      case Service.Cis  => cisNextPage(value, service, sid, mode)
      case Service.Paye => payeNextPage(value, service, sid, mode)
    }

  def onPageLoad(service: Service, sid: Option[String], mode: Mode): Action[AnyContent] =
    (identify(service) andThen getData andThen requireData).async {
      implicit request =>
        getReasons(service).map {
          case Left(result) =>
            result

          case Right(reasons) =>
            val preparedForm = request.userAnswers.get(WhyYouAreAppealingPage) match {
              case None        => form
              case Some(value) => form.fill(value)
            }
            Ok(view(service, preparedForm, reasons, mode))
        }.recover{
          case ex =>
            logger.error(s"[WhyYouAreAppealingController][onPageLoad] Unexpected failure: ${ex.getMessage}")
            Redirect(controllers.routes.JourneyRecoveryController.onPageLoad())
        }
    }
  
  def onSubmit(service: Service, sid: Option[String], mode: Mode): Action[AnyContent] =
    (identify(service) andThen getData andThen requireData).async {
      implicit request =>
        getReasons(service).flatMap {
          case Left(result) =>
            Future.successful(result)

          case Right(reasons) =>
            form.bindFromRequest().fold(
              formWithErrors =>
                Future.successful(BadRequest(view(service, formWithErrors, reasons, mode))),

              value =>
                if (!reasons.contains(value)) {
                  val formWithError =
                    form.bindFromRequest().withError("value", "whyYouAreAppealing.error.required")

                  Future.successful(BadRequest(view(service, formWithError, reasons, mode)))
                } else {
                  for {
                    updatedAnswers <- Future.fromTry(
                      request.userAnswers.set(WhyYouAreAppealingPage, value)
                    )

                    finalAnswers <- Future.fromTry {
                      if !request.userAnswers.get(WhyYouAreAppealingPage).contains(value) then
                        updatedAnswers
                          .remove(ExcuseEndDateKnownPage)
                          .flatMap(_.remove(ExcuseEndDatePage))
                          .flatMap(_.remove(CisContractorEndDatePage))
                          .flatMap(_.remove(FileReturnDatePage))
                          .flatMap(_.remove(AdditionalDetailsPage))
                      else Success(updatedAnswers)
                    }

                    _ <- sessionRepository.set(finalAnswers)

                  } yield nextPage(value, service, sid, mode)
                }
            )
        }.recover{
          case ex =>
            logger.error(s"[WhyYouAreAppealingController][onSubmit] Unexpected failure: ${ex.getMessage}")
            Redirect(controllers.routes.JourneyRecoveryController.onPageLoad())
        }
    }
}
