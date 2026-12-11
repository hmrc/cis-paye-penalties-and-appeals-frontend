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

import com.google.inject.Inject
import config.FrontendAppConfig
import controllers.routes
import models.requests.EntryRequest
import play.api.Logging
import play.api.mvc.*
import play.api.mvc.Results.*
import uk.gov.hmrc.auth.core.*
import uk.gov.hmrc.auth.core.AffinityGroup.Agent
import uk.gov.hmrc.auth.core.retrieve.v2.Retrievals
import uk.gov.hmrc.auth.core.retrieve.~
import uk.gov.hmrc.http.HeaderCarrier
import uk.gov.hmrc.play.http.HeaderCarrierConverter
import utils.AuthUtils

import scala.concurrent.{ExecutionContext, Future}

/** For the old style entry links. It only says whether the user is an agent, because the service roots check
  * the enrolment for everyone else. An agent must hold an activated IR-PAYE-AGENT enrolment.
  * No session goes to sign in and comes back to the same link.
  */
trait EntryIdentifierAction extends ActionBuilder[EntryRequest, AnyContent] with ActionFunction[Request, EntryRequest]

class AuthenticatedEntryIdentifierAction @Inject()(
                                                    override val authConnector: AuthConnector,
                                                    config: FrontendAppConfig,
                                                    val parser: BodyParsers.Default
                                                  )
                                                  (implicit val executionContext: ExecutionContext)
  extends EntryIdentifierAction with AuthorisedFunctions with Logging {

  override def invokeBlock[A](request: Request[A], block: EntryRequest[A] => Future[Result]): Future[Result] = {

    implicit val hc: HeaderCarrier = HeaderCarrierConverter.fromRequestAndSession(request, request.session)

    authorised().retrieve(
      Retrievals.internalId and
        Retrievals.allEnrolments and
        Retrievals.affinityGroup
    ) {
      case Some(internalId) ~ Enrolments(enrolments) ~ Some(Agent) =>
        if (AuthUtils.agentReference(enrolments).isDefined) {
          block(EntryRequest(request, internalId, isAgent = true))
        } else {
          logger.warn("AuthenticatedEntryIdentifierAction - agent has no activated IR-PAYE-AGENT enrolment")
          Future.successful(Redirect(routes.UnauthorisedController.onPageLoad()))
        }
      case Some(internalId) ~ _ ~ Some(_) =>
        block(EntryRequest(request, internalId, isAgent = false))
      case _ =>
        logger.warn("AuthenticatedEntryIdentifierAction - unable to retrieve internal id or affinity group")
        Future.successful(Redirect(routes.UnauthorisedController.onPageLoad()))
    } recover {
      case _: NoActiveSession =>
        Redirect(config.loginUrl, Map("continue" -> Seq(config.loginContinueUrlForPath(request.path))))
      case _: AuthorisationException =>
        Redirect(routes.UnauthorisedController.onPageLoad())
    }
  }
}
