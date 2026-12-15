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

package controllers

import controllers.actions.{AgentAuthorisationGuard, EntryIdentifierAction}
import models.{EmployerReference, Service, UserAnswers}
import play.api.Logging
import play.api.mvc.{Action, AnyContent, MessagesControllerComponents, Result}
import repositories.SessionRepository
import uk.gov.hmrc.http.HeaderCarrier
import uk.gov.hmrc.play.bootstrap.frontend.controller.FrontendBaseController
import utils.{AgentClientSession, AuthUtils}

import javax.inject.Inject
import scala.concurrent.{ExecutionContext, Future}

/** The old style links from cis-manage-frontend, /cis/org/{number}/{reference}/appeal and the PAYE one.
  * An agent has the client's numbers in the link, so run the agent guard, keep the client in the session
  * and send them to the penalties page for that service. Anyone else just goes to their service root.
  */
class AgentEntryController @Inject()(
                                      val controllerComponents: MessagesControllerComponents,
                                      identify: EntryIdentifierAction,
                                      guard: AgentAuthorisationGuard,
                                      sessionRepository: SessionRepository
                                    )(implicit ec: ExecutionContext) extends FrontendBaseController with Logging {

  def cis(taxOfficeNumber: String, taxOfficeReference: String): Action[AnyContent] =
    entry(Service.Cis, taxOfficeNumber, taxOfficeReference)

  def paye(taxOfficeNumber: String, taxOfficeReference: String): Action[AnyContent] =
    entry(Service.Paye, taxOfficeNumber, taxOfficeReference)

  private def entry(service: Service, taxOfficeNumber: String, taxOfficeReference: String): Action[AnyContent] =
    identify.async { implicit request =>
      if (!request.isAgent) {
        Future.successful(Redirect(routes.IndexController.onPageLoad(service)))
      } else if (!AuthUtils.isValidTaxOfficeNumber(taxOfficeNumber) || taxOfficeReference.trim.isEmpty) {
        logger.warn(s"[AgentEntryController][entry] Invalid client reference in the ${service.root} entry link")
        Future.successful(Redirect(routes.JourneyRecoveryController.onPageLoad()))
      } else {
        check(service, taxOfficeNumber, taxOfficeReference).flatMap {
          case Left(result) =>
            Future.successful(result)
          case Right(_) =>
            // Answers are kept per user, not per client, so start with an empty set for this client.
            // The penalties page needs the record to exist, same as the normal start page creates.
            sessionRepository.set(UserAnswers(request.userId)).map { _ =>
              Redirect(controllers.pas.routes.AppealablePenaltiesController.onPageLoad(service, Some(1)))
                .addingToSession(AgentClientSession.entries(service, EmployerReference(taxOfficeNumber, taxOfficeReference))*)
            }
        }
      }
    }

  private def check(service: Service, number: String, reference: String)(implicit hc: HeaderCarrier): Future[Either[Result, Unit]] =
    service match {
      case Service.Cis  => guard.checkCisAgent(number, reference)
      case Service.Paye => guard.checkPayeAgent(number, reference)
    }
}
