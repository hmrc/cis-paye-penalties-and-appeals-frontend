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
import models.requests.EntryRequest
import play.api.mvc.{Action, AnyContent, BodyParsers, Result}
import play.api.test.FakeRequest
import play.api.test.Helpers.*
import uk.gov.hmrc.auth.core.*

import scala.concurrent.ExecutionContext.Implicits.global
import scala.concurrent.Future

class EntryIdentifierActionSpec extends SpecBase {

  class Harness(authAction: EntryIdentifierAction) {
    def onPageLoad(): Action[AnyContent] = authAction { (request: EntryRequest[AnyContent]) => play.api.mvc.Results.Ok(request.isAgent.toString) }
  }

  private val agentEnrolment = Enrolment("IR-PAYE-AGENT", Seq(EnrolmentIdentifier("IRAgentReference", "ABC123")), "Activated")

  private def run(connector: AuthConnector)(assertions: (FrontendAppConfig, Future[Result]) => Any): Unit = {
    val application = applicationBuilder(userAnswers = None).build()
    running(application) {
      val bodyParsers = application.injector.instanceOf[BodyParsers.Default]
      val appConfig   = application.injector.instanceOf[FrontendAppConfig]
      val action      = new AuthenticatedEntryIdentifierAction(connector, appConfig, bodyParsers)
      assertions(appConfig, new Harness(action).onPageLoad()(FakeRequest(GET, "/cis/org/754/EZ00100/appeal")))
    }
  }

  "Entry Identifier Action" - {

    "must pass an agent with an activated IR-PAYE-AGENT enrolment as an agent" in {
      run(new FakeSucceedingAuthConnector(Some("id"), Set(agentEnrolment), Some(AffinityGroup.Agent))) { (_, result) =>
        status(result) mustBe OK
        contentAsString(result) mustBe "true"
      }
    }

    "must pass an organisation as not an agent" in {
      run(new FakeSucceedingAuthConnector(Some("id"), Set.empty, Some(AffinityGroup.Organisation))) { (_, result) =>
        status(result) mustBe OK
        contentAsString(result) mustBe "false"
      }
    }

    "must send an agent with no IR-PAYE-AGENT enrolment to unauthorised" in {
      run(new FakeSucceedingAuthConnector(Some("id"), Set.empty, Some(AffinityGroup.Agent))) { (_, result) =>
        status(result) mustBe SEE_OTHER
        redirectLocation(result).value mustBe routes.UnauthorisedController.onPageLoad().url
      }
    }

    "must send a user with no internal id to unauthorised" in {
      run(new FakeSucceedingAuthConnector(None, Set(agentEnrolment), Some(AffinityGroup.Agent))) { (_, result) =>
        status(result) mustBe SEE_OTHER
        redirectLocation(result).value mustBe routes.UnauthorisedController.onPageLoad().url
      }
    }

    "when the user hasn't logged in must sign in and come back to the same link" in {
      run(new FakeFailingAuthConnector(new MissingBearerToken)) { (appConfig, result) =>
        status(result) mustBe SEE_OTHER
        val location = redirectLocation(result).value
        location must startWith(appConfig.loginUrl)
        location must include("cis%2Forg%2F754%2FEZ00100%2Fappeal")
      }
    }

    "when auth fails with an authorisation exception must redirect to unauthorised" in {
      run(new FakeFailingAuthConnector(new InsufficientEnrolments)) { (_, result) =>
        status(result) mustBe SEE_OTHER
        redirectLocation(result).value mustBe routes.UnauthorisedController.onPageLoad().url
      }
    }
  }
}
