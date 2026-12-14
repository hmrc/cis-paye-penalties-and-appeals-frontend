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
import models.Service
import controllers.actions.*
import models.EmployerReference
import pages.pas.SendYourAppealPage
import play.api.i18n.Lang.logger
import play.api.i18n.{I18nSupport, MessagesApi}
import play.api.mvc.{Action, AnyContent, MessagesControllerComponents}
import uk.gov.hmrc.play.bootstrap.frontend.controller.FrontendBaseController
import utils.DateTimeFormats.formatTimestamp
import views.html.pas.CisAppealReceivedView

import javax.inject.Inject

class CisAppealReceivedController @Inject()(
                                       override val messagesApi: MessagesApi,
                                       identify: IdentifierActionProvider,
                                       getData: DataRetrievalAction,
                                       requireData: DataRequiredAction,
                                       val controllerComponents: MessagesControllerComponents,
                                       view: CisAppealReceivedView
                                     )(appConfig: FrontendAppConfig) extends FrontendBaseController with I18nSupport {

  private val onwardUrl = appConfig.manageCisAccountOrgUrl

  def onPageLoad(service: Service, sid: Option[String]): Action[AnyContent] = (identify(service) andThen getData andThen requireData) {
    implicit request =>
      val EmployerReference(hmrcOfficeNumber, schemeReferenceNumber) = request.employerReference
      request.userAnswers.get(SendYourAppealPage) match {
        case Some(receipt) =>
          val formattedTimestamp = formatTimestamp(receipt.submissionTimestamp)
              Ok(view(service, 
                formattedTimestamp,
                receipt.acknowledgementReference,
                onwardUrl,
                appConfig.cisOrgGenericNoticesUrl(hmrcOfficeNumber, schemeReferenceNumber)
              ))
        case None =>
          logger.error(s"[AppealConfirmationController][onPageLoad] Could not retrieve submission details for request: $request")
          Redirect(controllers.routes.JourneyRecoveryController.onPageLoad())
      }
  }
}
