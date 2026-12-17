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
import models.{EmployerReference, GetAppealablePenaltiesRequest, GetAppealablePenaltiesResponse, Service}
import controllers.actions.{DataRequiredAction, DataRetrievalAction, IdentifierActionProvider}
import controllers.routes.JourneyRecoveryController
import models.Service.{Cis, Paye}
import play.api.Logging
import play.api.i18n.{I18nSupport, MessagesApi}
import play.api.mvc.{Action, AnyContent, MessagesControllerComponents}
import services.CisPayePasService
import uk.gov.hmrc.http.HeaderCarrier
import uk.gov.hmrc.play.bootstrap.frontend.controller.FrontendBaseController
import viewmodels.appealablePenalties.AppealablePenaltiesViewModel
import views.html.pas.AppealablePenaltiesView

import javax.inject.*
import scala.concurrent.{ExecutionContext, Future}

@Singleton
class AppealablePenaltiesController @Inject()(
                                             override val messagesApi: MessagesApi,
                                             val controllerComponents: MessagesControllerComponents,
                                             identify: IdentifierActionProvider,
                                             getData: DataRetrievalAction,
                                             requireData: DataRequiredAction,
                                             cisPayePasService: CisPayePasService,
                                             view: AppealablePenaltiesView
                                           )(implicit ec: ExecutionContext, appConfig: FrontendAppConfig) extends FrontendBaseController with I18nSupport with Logging {

  private val rowsPerPage = 10

  def onPageLoad(service: Service, sid: Option[String], page: Option[Int]): Action[AnyContent] = (identify(service) andThen getData andThen requireData).async { implicit request =>
    val currentPage = page.getOrElse(1)
    val (startRow, endRow) = getRowNumbers(currentPage)
    val EmployerReference(hmrcOfficeNumber, schemeReferenceNumber) = request.employerReference

    val getAppealablePenaltiesRequest = GetAppealablePenaltiesRequest(hmrcOfficeNumber, schemeReferenceNumber, startRow, endRow)

    getAppealablePenalties(getAppealablePenaltiesRequest, service).map { response =>
        AppealablePenaltiesViewModel.toViewModel(service, sid, response, currentPage, getOnwardUrl(service), true) match {
          case Some(viewModel) => Ok(view(service, viewModel))
          case None            => Redirect(controllers.pas.routes.AppealablePenaltiesController.onPageLoad(service, sid, Some(1)))
        }
      } recover {
          case ex =>
            logger.error(s"[AppealablePenaltiesController][onPageLoad] Unexpected failure: ${ex.getMessage}")
            Redirect(JourneyRecoveryController.onPageLoad())
      }
  }

  private def getRowNumbers(currentPage: Int): (Int, Int) =
    val startRow = if (currentPage == 1) 0 else ((currentPage - 1) * rowsPerPage) + 1
    val endRow = currentPage * rowsPerPage
    (startRow, endRow)

  // TODO: Once authentication is set up route will depend on if the user is from CIS/PAYE and if they are a contractor or agent
  private def getOnwardUrl(service: Service): String =
    service match {
      case Cis => appConfig.manageCisAccountOrgUrl
      case Paye => "#" // TODO: Update to Manage PAYE link once confirmed
    }

  private def getAppealablePenalties(request: GetAppealablePenaltiesRequest, service: Service)
                                    (implicit headerCarrier: HeaderCarrier): Future[GetAppealablePenaltiesResponse] =
    service match {
      case Cis => cisPayePasService.getCisAppealablePenalties(request)
      case Paye => cisPayePasService.getPayeAppealablePenalties(request)
    }

}
