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
import play.api.Logging
import play.api.mvc.*
import play.api.mvc.Results.*
import uk.gov.hmrc.auth.core.*
import uk.gov.hmrc.auth.core.AffinityGroup.{Agent, Organisation}
import uk.gov.hmrc.auth.core.retrieve.v2.Retrievals
import uk.gov.hmrc.auth.core.retrieve.~
import uk.gov.hmrc.http.HeaderCarrier
import uk.gov.hmrc.play.http.HeaderCarrierConverter
import utils.AuthUtils

import scala.concurrent.{ExecutionContext, Future}

/** For the shared pages that CIS, PAYE and agent journeys all land on, such as journey recovery.
  * The user must hold an activated CIS or PAYE enrolment, or be an agent with an activated IR-PAYE-AGENT enrolment.
  * It doesn't care which service the user is on. Anyone else goes to the unauthorised page, and no session goes to sign in.
  */
trait AnyServiceIdentifierAction extends ActionBuilder[Request, AnyContent] with ActionFunction[Request, Request]

class AuthenticatedAnyServiceIdentifierAction @Inject()(
                                                         override val authConnector: AuthConnector,
                                                         config: FrontendAppConfig,
                                                         val parser: BodyParsers.Default
                                                       )
                                                       (implicit val executionContext: ExecutionContext)
  extends AnyServiceIdentifierAction with AuthorisedFunctions with Logging {

  override def invokeBlock[A](request: Request[A], block: Request[A] => Future[Result]): Future[Result] = {

    implicit val hc: HeaderCarrier = HeaderCarrierConverter.fromRequestAndSession(request, request.session)

    authorised().retrieve(
      Retrievals.internalId and
        Retrievals.allEnrolments and
        Retrievals.affinityGroup
    ) {
      case Some(_) ~ Enrolments(enrolments) ~ Some(affinityGroup) if hasServiceEnrolment(affinityGroup, enrolments) =>
        block(request)
      case _ =>
        logger.warn("AuthenticatedAnyServiceIdentifierAction - no activated CIS, PAYE or agent enrolment")
        Future.successful(Redirect(routes.UnauthorisedController.onPageLoad()))
    } recover {
      case _: NoActiveSession =>
        Redirect(config.loginUrl, Map("continue" -> Seq(config.loginContinueUrl)))
      case _: AuthorisationException =>
        Redirect(routes.UnauthorisedController.onPageLoad())
    }
  }

  private def hasServiceEnrolment(affinityGroup: AffinityGroup, enrolments: Set[Enrolment]): Boolean =
    affinityGroup match {
      case Organisation =>
        AuthUtils.contractorReference(enrolments).isDefined || AuthUtils.payeEmployerReference(enrolments).isDefined
      case Agent =>
        AuthUtils.agentReference(enrolments).isDefined
      case _ =>
        false
    }
}
