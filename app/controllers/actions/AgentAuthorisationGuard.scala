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

package controllers.actions

import controllers.routes
import models.{AgentAuthoriseRequest, AgentAuthoriseResponse}
import play.api.Logging
import play.api.mvc.Result
import play.api.mvc.Results.Redirect
import services.ClientListService
import uk.gov.hmrc.http.{HeaderCarrier, UpstreamErrorResponse}

import javax.inject.Inject
import scala.concurrent.{ExecutionContext, Future}

/**
 * Checks, through the backend, that a signed in agent can act for a CIS contractor.
 * Left is the redirect to send the user to, Right means the agent is authorised.
 *
 * All outcome to page mapping is in [[AgentAuthorisationGuard.redirectFor]] so it can be changed in one place.
 */
class AgentAuthorisationGuard @Inject()(clientListService: ClientListService)(implicit ec: ExecutionContext) extends Logging {

  def checkCisAgent(hmrcOfficeNumber: String, schemeReferenceNumber: String)
                   (implicit hc: HeaderCarrier): Future[Either[Result, Unit]] =
    clientListService
      .authoriseCisAgent(AgentAuthoriseRequest(hmrcOfficeNumber, schemeReferenceNumber))
      .map {
        case AgentAuthoriseResponse(true, _) =>
          Right(())
        case AgentAuthoriseResponse(false, reason) =>
          logger.warn(s"[AgentAuthorisationGuard][checkCisAgent] Agent not authorised, reason: ${reason.getOrElse("unknown")}")
          Left(AgentAuthorisationGuard.redirectFor(reason))
      }
      .recover {
        case UpstreamErrorResponse(_, 403, _, _) =>
          logger.warn("[AgentAuthorisationGuard][checkCisAgent] Backend rejected the agent (403)")
          Left(AgentAuthorisationGuard.unauthorised)
        case e =>
          logger.error(s"[AgentAuthorisationGuard][checkCisAgent] Authorise call failed: ${e.getMessage}", e)
          Left(AgentAuthorisationGuard.systemError)
      }
}

object AgentAuthorisationGuard {

  // Stand-ins until the page mapping is confirmed: lost access and system error pages do not exist yet.
  def unauthorised: Result = Redirect(routes.UnauthorisedController.onPageLoad())
  def systemError: Result  = Redirect(routes.JourneyRecoveryController.onPageLoad())

  def redirectFor(reason: Option[String]): Result = reason match {
    case Some("NoClientRelationship") => systemError
    case _                            => unauthorised
  }
}
