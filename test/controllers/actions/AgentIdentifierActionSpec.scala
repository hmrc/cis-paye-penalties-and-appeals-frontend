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
import play.api.mvc.{Action, AnyContent, BodyParsers, Results}
import play.api.test.FakeRequest
import play.api.test.Helpers.*
import uk.gov.hmrc.auth.core.*

import scala.concurrent.ExecutionContext.Implicits.global
import scala.concurrent.Future

class AgentIdentifierActionSpec extends SpecBase {

  class Harness(authAction: AgentIdentifierAction) {
    def onPageLoad(): Action[AnyContent] = authAction { request => Results.Ok(request.irAgentReference) }
  }

  private def irPayeAgent(reference: String = "ABC123", state: String = "Activated") =
    Enrolment("IR-PAYE-AGENT", Seq(EnrolmentIdentifier("IRAgentReference", reference)), state)

  private def run(connector: AuthConnector)(assertions: (FrontendAppConfig, Future[play.api.mvc.Result]) => Any): Unit = {
    val application = applicationBuilder(userAnswers = None).build()
    running(application) {
      val bodyParsers = application.injector.instanceOf[BodyParsers.Default]
      val appConfig   = application.injector.instanceOf[FrontendAppConfig]
      val action      = new AuthenticatedAgentIdentifierAction(connector, appConfig, bodyParsers)
      assertions(appConfig, new Harness(action).onPageLoad()(FakeRequest()))
    }
  }

  private def unauthorised(result: Future[play.api.mvc.Result]): Unit = {
    status(result) mustBe SEE_OTHER
    redirectLocation(result).value mustBe routes.UnauthorisedController.onPageLoad().url
  }

  "Agent Identifier Action" - {

    "when the user is an agent with an activated IR-PAYE-AGENT enrolment" - {
      "must run the block with the IRAgentReference" in {
        run(new FakeSucceedingAuthConnector(Some("id"), Set(irPayeAgent()), Some(AffinityGroup.Agent))) { (_, result) =>
          status(result) mustBe OK
          contentAsString(result) mustBe "ABC123"
        }
      }
    }

    "when the user is not an agent" - {
      "must redirect to the unauthorised page" in {
        run(new FakeSucceedingAuthConnector(Some("id"), Set(irPayeAgent()), Some(AffinityGroup.Organisation))) { (_, result) => unauthorised(result) }
      }
    }

    "when the agent has no IR-PAYE-AGENT enrolment" - {
      "must redirect to the unauthorised page" in {
        run(new FakeSucceedingAuthConnector(Some("id"), Set.empty, Some(AffinityGroup.Agent))) { (_, result) => unauthorised(result) }
      }
    }

    "when the IR-PAYE-AGENT enrolment is not activated" - {
      "must redirect to the unauthorised page" in {
        run(new FakeSucceedingAuthConnector(Some("id"), Set(irPayeAgent(state = "Inactive")), Some(AffinityGroup.Agent))) { (_, result) => unauthorised(result) }
      }
    }

    "when the IRAgentReference is invalid" - {
      "must redirect to the unauthorised page" in {
        run(new FakeSucceedingAuthConnector(Some("id"), Set(irPayeAgent(reference = "AB")), Some(AffinityGroup.Agent))) { (_, result) => unauthorised(result) }
      }
    }

    "when the internal id is missing" - {
      "must redirect to the unauthorised page" in {
        run(new FakeSucceedingAuthConnector(None, Set(irPayeAgent()), Some(AffinityGroup.Agent))) { (_, result) => unauthorised(result) }
      }
    }

    "when the user hasn't logged in" - {
      "must redirect to log in" in {
        run(new FakeFailingAuthConnector(new MissingBearerToken)) { (appConfig, result) =>
          status(result) mustBe SEE_OTHER
          redirectLocation(result).value must startWith(appConfig.loginUrl)
        }
      }
    }

    "when auth fails with an authorisation exception" - {
      "must redirect to the unauthorised page" in {
        run(new FakeFailingAuthConnector(new InsufficientEnrolments)) { (_, result) => unauthorised(result) }
      }
    }
  }
}
