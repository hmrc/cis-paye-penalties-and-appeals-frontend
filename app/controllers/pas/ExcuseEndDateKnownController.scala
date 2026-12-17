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

import controllers.actions.*
import models.Service
import forms.pas.ExcuseEndDateKnownFormProvider
import models.{CheckMode, Mode, NormalMode}
import navigation.Navigator
import pages.pas.{ExcuseEndDateKnownPage, ExcuseEndDatePage}
import play.api.i18n.{I18nSupport, MessagesApi}
import play.api.mvc.{Action, AnyContent, MessagesControllerComponents}
import repositories.SessionRepository
import uk.gov.hmrc.play.bootstrap.frontend.controller.FrontendBaseController
import views.html.pas.ExcuseEndDateKnownView

import javax.inject.{Inject, Singleton}
import scala.util.Success
import scala.concurrent.{ExecutionContext, Future}

@Singleton
class ExcuseEndDateKnownController @Inject()(
                                         override val messagesApi: MessagesApi,
                                         sessionRepository: SessionRepository,
                                         navigator: Navigator,
                                         identify: IdentifierActionProvider,
                                         getData: DataRetrievalAction,
                                         requireData: DataRequiredAction,
                                         formProvider: ExcuseEndDateKnownFormProvider,
                                         val controllerComponents: MessagesControllerComponents,
                                         view: ExcuseEndDateKnownView
                                 )(implicit ec: ExecutionContext) extends FrontendBaseController with I18nSupport {

  val form = formProvider()

  def onPageLoad(service: Service, sid: Option[String], mode: Mode): Action[AnyContent] = (identify(service) andThen getData andThen requireData) {
    implicit request =>

      val preparedForm = request.userAnswers.get(ExcuseEndDateKnownPage) match {
        case None => form
        case Some(value) => form.fill(value)
      }

      Ok(view(service, preparedForm, mode))
  }

  def onSubmit(service: Service, sid: Option[String], mode: Mode): Action[AnyContent] = (identify(service) andThen getData andThen requireData).async {
    implicit request =>

      form.bindFromRequest().fold(
        formWithErrors =>
          Future.successful(BadRequest(view(service, formWithErrors, mode))),

        value =>
          for {
            updatedAnswers <- Future.fromTry(request.userAnswers.set(ExcuseEndDateKnownPage, value))
            finalAnswers <- Future.fromTry {
              if !value then updatedAnswers.remove(ExcuseEndDatePage)
              else Success(updatedAnswers)
            }
            _            <- sessionRepository.set(finalAnswers)
          } yield {
            if (!value && mode == NormalMode) {
              Redirect(controllers.pas.routes.AdditionalDetailsController.onPageLoad(service, sid, mode))
            } else if (value && mode == CheckMode && finalAnswers.get(ExcuseEndDatePage).isEmpty) {
              Redirect(controllers.pas.routes.ExcuseEndDateController.onPageLoad(service, sid, mode))
            } else {
              Redirect(navigator.nextPage(service, sid, ExcuseEndDateKnownPage, mode, updatedAnswers))
            }
          }
      )
  }
}
