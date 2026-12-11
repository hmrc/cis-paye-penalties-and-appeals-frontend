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

import base.SpecBase
import config.FrontendAppConfig
import controllers.routes
import models.{EmployerReference, Service}
import play.api.mvc.{Action, AnyContent, BodyParsers, Results}
import play.api.test.FakeRequest
import play.api.test.Helpers.*
import uk.gov.hmrc.auth.core.*
import utils.AgentClientSession

import scala.concurrent.ExecutionContext.Implicits.global

/** An agent has no CIS or PAYE enrolment, so the service identifiers take the client from the session. */
class AgentClientIdentifierSpec extends SpecBase {

  private val client = EmployerReference("754", "EZ00100")

  private val agentEnrolment = Enrolment("IR-PAYE-AGENT", Seq(EnrolmentIdentifier("IRAgentReference", "ABC123")), "Activated")

  class Harness(authAction: IdentifierAction) {
    def onPageLoad(): Action[AnyContent] = authAction { request => Results.Ok(request.employerReference.toString) }
  }

  class FlagHarness(authAction: IdentifierAction) {
    def onPageLoad(): Action[AnyContent] = authAction { request => Results.Ok(request.isAgent.toString) }
  }

  private def agentConnector = new FakeSucceedingAuthConnector(Some("id"), Set(agentEnrolment), Some(AffinityGroup.Agent))

  private def runCis(connector: AuthConnector, session: Seq[(String, String)])(assertions: scala.concurrent.Future[play.api.mvc.Result] => Any): Unit = {
    val application = applicationBuilder(userAnswers = None).build()
    running(application) {
      val bodyParsers = application.injector.instanceOf[BodyParsers.Default]
      val appConfig   = application.injector.instanceOf[FrontendAppConfig]
      val action      = new AuthenticatedIdentifierAction(connector, appConfig, bodyParsers)
      assertions(new Harness(action).onPageLoad()(FakeRequest().withSession(session*)))
    }
  }

  private def unauthorised(result: scala.concurrent.Future[play.api.mvc.Result]): Unit = {
    status(result) mustBe SEE_OTHER
    redirectLocation(result).value mustBe routes.UnauthorisedController.onPageLoad().url
  }

  "An agent on the CIS root" - {

    "must run the block with the client held in the session" in {
      runCis(agentConnector, AgentClientSession.entries(Service.Cis, client)) { result =>
        status(result) mustBe OK
        contentAsString(result) mustBe client.toString
      }
    }

    "must mark the request as coming from an agent" in {
      val application = applicationBuilder(userAnswers = None).build()
      running(application) {
        val bodyParsers = application.injector.instanceOf[BodyParsers.Default]
        val appConfig   = application.injector.instanceOf[FrontendAppConfig]
        val action      = new AuthenticatedIdentifierAction(agentConnector, appConfig, bodyParsers)
        val result      = new FlagHarness(action).onPageLoad()(FakeRequest().withSession(AgentClientSession.entries(Service.Cis, client)*))

        contentAsString(result) mustBe "true"
      }
    }

    "must go to unauthorised when there is no client in the session" in {
      runCis(agentConnector, Seq.empty) { result => unauthorised(result) }
    }

    "must go to unauthorised when the client was authorised for the PAYE service" in {
      runCis(agentConnector, AgentClientSession.entries(Service.Paye, client)) { result => unauthorised(result) }
    }

    "must go to unauthorised without an activated IR-PAYE-AGENT enrolment" in {
      val connector = new FakeSucceedingAuthConnector(Some("id"), Set.empty, Some(AffinityGroup.Agent))

      runCis(connector, AgentClientSession.entries(Service.Cis, client)) { result => unauthorised(result) }
    }
  }
}
