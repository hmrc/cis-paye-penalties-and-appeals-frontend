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
import models.requests.SplitterRequest
import play.api.Logging
import play.api.mvc.*
import uk.gov.hmrc.auth.core.*
import uk.gov.hmrc.auth.core.AffinityGroup.{Agent, Organisation}
import uk.gov.hmrc.auth.core.retrieve.v2.Retrievals
import uk.gov.hmrc.auth.core.retrieve.~
import uk.gov.hmrc.http.HeaderCarrier
import uk.gov.hmrc.play.http.HeaderCarrierConverter
import utils.AuthUtils

import scala.concurrent.{ExecutionContext, Future}

trait OptionalIdentifierAction extends ActionBuilder[SplitterRequest, AnyContent] with ActionFunction[Request, SplitterRequest]

/** For the splitter in front of the new service. It never turns anyone away, it only works out what to check the allow list with:
  * the agent reference for an agent with an activated IR-PAYE-AGENT enrolment, or office/reference for an organisation with an
  * activated CIS or PAYE employer enrolment. Anyone else, or no session, has no identifier and the splitter sends them to legacy.
  */
class AuthenticatedSplitterIdentifierAction @Inject()(
                                                       override val authConnector: AuthConnector,
                                                       val parser: BodyParsers.Default
                                                     )
                                                     (implicit val executionContext: ExecutionContext)
  extends OptionalIdentifierAction with AuthorisedFunctions with Logging {

  override def invokeBlock[A](request: Request[A], block: SplitterRequest[A] => Future[Result]): Future[Result] = {

    implicit val hc: HeaderCarrier = HeaderCarrierConverter.fromRequestAndSession(request, request.session)

    authorised().retrieve(
      Retrievals.internalId and
        Retrievals.allEnrolments and
        Retrievals.affinityGroup
    ) {
      case Some(_) ~ Enrolments(enrolments) ~ Some(Organisation) =>
        val reference = AuthUtils.contractorReference(enrolments).orElse(AuthUtils.payeEmployerReference(enrolments))
        block(SplitterRequest(request, reference.map(ref => s"${ref.hmrcOfficeNumber}/${ref.schemeReferenceNumber}")))
      case Some(_) ~ Enrolments(enrolments) ~ Some(Agent) =>
        block(SplitterRequest(request, AuthUtils.agentReference(enrolments)))
      case _ =>
        block(SplitterRequest(request, None))
    } recoverWith {
      case _: NoActiveSession =>
        block(SplitterRequest(request, None))
      case e: AuthorisationException =>
        logger.warn(s"AuthenticatedSplitterIdentifierAction - ${e.getClass.getSimpleName}")
        block(SplitterRequest(request, None))
    }
  }
}
