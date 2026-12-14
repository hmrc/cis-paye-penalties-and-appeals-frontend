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
import forms.pas.ExcuseEndDateFormProvider
import models.WhyYouAreAppealing.{cisExcuseGroup1, cisPayeExcuseGroup3, payeExcuseGroup2}
import models.{Mode, Service, WhyYouAreAppealing}
import navigation.Navigator
import pages.pas.{ExcuseEndDatePage, WhyYouAreAppealingPage}
import play.api.data.Form
import play.api.i18n.{I18nSupport, MessagesApi}
import play.api.mvc.{Action, AnyContent, MessagesControllerComponents}
import repositories.SessionRepository
import uk.gov.hmrc.play.bootstrap.frontend.controller.FrontendBaseController
import views.html.pas.ExcuseEndDateView

import java.time.LocalDate
import javax.inject.{Inject, Singleton}
import scala.concurrent.{ExecutionContext, Future}

@Singleton
class ExcuseEndDateController @Inject()(
                                         override val messagesApi: MessagesApi,
                                         sessionRepository: SessionRepository,
                                         navigator: Navigator,
                                         identify: IdentifierActionProvider,
                                         getData: DataRetrievalAction,
                                         requireData: DataRequiredAction,
                                         formProvider: ExcuseEndDateFormProvider,
                                         val controllerComponents: MessagesControllerComponents,
                                         view: ExcuseEndDateView
                                     )(implicit ec: ExecutionContext) extends FrontendBaseController with I18nSupport {
  
  def onPageLoad(service: Service, sid: Option[String], mode: Mode): Action[AnyContent] = (identify(service) andThen getData andThen requireData) {
    implicit request =>

      val form: Form[LocalDate] = formProvider()

      getHintKey(request.userAnswers.get(WhyYouAreAppealingPage), service).map { hintKey =>

        val preparedForm = request.userAnswers.get(ExcuseEndDatePage) match {
          case None => form
          case Some(value) => form.fill(value)
        }

        Ok(view(service, preparedForm, hintKey, mode))
      }.getOrElse(
        Redirect(controllers.pas.routes.WhyYouAreAppealingController.onPageLoad(service, sid, mode))
      )
  }

  def onSubmit(service: Service, sid: Option[String], mode: Mode): Action[AnyContent] = (identify(service) andThen getData andThen requireData).async {
    implicit request =>

      val form = formProvider()

      getHintKey(request.userAnswers.get(WhyYouAreAppealingPage), service).map { hintKey =>
        form.bindFromRequest().fold(
          formWithErrors =>
            Future.successful(BadRequest(view(service, formWithErrors, hintKey, mode))),

          value =>
            for {
              updatedAnswers <- Future.fromTry(request.userAnswers.set(ExcuseEndDatePage, value))
              _ <- sessionRepository.set(updatedAnswers)
            } yield Redirect(navigator.nextPage(service, sid, ExcuseEndDatePage, mode, updatedAnswers))
        )
      }.getOrElse(
        Future.successful(Redirect(controllers.pas.routes.WhyYouAreAppealingController.onPageLoad(service, sid, mode)))
      )
  }

  private def getHintKey(reasonAnswer: Option[WhyYouAreAppealing], service: Service): Option[String] =
    val groups = Map(
      if(service == Service.Cis) cisExcuseGroup1 -> "hint1" else payeExcuseGroup2 -> "hint1",
      cisPayeExcuseGroup3 -> "hint2"
    )
    
    reasonAnswer.flatMap { answer =>
      groups.collectFirst {
        case (seq, name) if seq.contains(answer) => name
      }
    }
}
