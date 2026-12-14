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
import models.Service
import forms.pas.WhyYouAreAppealingFormProvider
import models.{Mode, WhyYouAreAppealing}
import pages.pas.*
import play.api.i18n.{I18nSupport, MessagesApi}
import play.api.mvc.{Action, AnyContent, MessagesControllerComponents}
import repositories.SessionRepository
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
                                       val controllerComponents: MessagesControllerComponents,
                                       view: WhyYouAreAppealingView
                                     )(implicit ec: ExecutionContext, appConfig: FrontendAppConfig) extends FrontendBaseController with I18nSupport {

  val form = formProvider()

  // TODO: DTR-10272: get correct appeal reasons based on service (& penalty type if PAYE)
  val reasons: Seq[WhyYouAreAppealing] = appConfig.cisReasons

  def onPageLoad(service: Service, sid: Option[String], mode: Mode): Action[AnyContent] = (identify(service) andThen getData andThen requireData) {
    implicit request =>

      val preparedForm = request.userAnswers.get(WhyYouAreAppealingPage) match {
        case None => form
        case Some(value) => form.fill(value)
      }

      Ok(view(service, preparedForm, reasons, mode))
  }

  def onSubmit(service: Service, sid: Option[String], mode: Mode): Action[AnyContent] = (identify(service) andThen getData andThen requireData).async {
    implicit request =>

      form.bindFromRequest().fold(
        formWithErrors =>
          Future.successful(BadRequest(view(service, formWithErrors, reasons, mode))),

        value =>
          for {
            updatedAnswers <- Future.fromTry(request.userAnswers.set(WhyYouAreAppealingPage, value))
            finalAnswers   <- Future.fromTry {
              if !request.userAnswers.get(WhyYouAreAppealingPage).contains(value) then
                updatedAnswers
                  .remove(ExcuseEndDateKnownPage)
                  .flatMap(_.remove(ExcuseEndDatePage))
                  .flatMap(_.remove(CisContractorEndDatePage))
                  .flatMap(_.remove(FileReturnDatePage))
                  .flatMap(_.remove(AdditionalDetailsPage))
              else
                Success(updatedAnswers)
            }
            _              <- sessionRepository.set(finalAnswers)
          } yield {
            value.toString match {
              case "3" | "6" | "21" | "7" | "8" | "13" =>
                Redirect(controllers.pas.routes.ExcuseEndDateController.onPageLoad(service, sid, mode))
              case "17" =>
                Redirect(controllers.pas.routes.ExcuseEndDateKnownController.onPageLoad(service, sid, mode))
              case "20" =>
                Redirect(controllers.pas.routes.CisContractorEndDateController.onPageLoad(service, sid, mode))
              case "5" =>
                Redirect(controllers.pas.routes.FileReturnDateController.onPageLoad(service, sid, mode))
              case "18" =>
                Redirect(controllers.pas.routes.SendYourAppealController.onPageLoad(service, sid))
            }
          }
      )
  }
}
