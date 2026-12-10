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

class AnyServiceIdentifierActionSpec extends SpecBase {

  class Harness(authAction: AnyServiceIdentifierAction) {
    def onPageLoad(): Action[AnyContent] = authAction { _ => Results.Ok("ok") }
  }

  private def enrolment(key: String, number: String = "123", reference: String = "AB123", state: String = "Activated") =
    Enrolment(key, Seq(EnrolmentIdentifier("TaxOfficeNumber", number), EnrolmentIdentifier("TaxOfficeReference", reference)), state)

  private def irPayeAgent(state: String = "Activated") =
    Enrolment("IR-PAYE-AGENT", Seq(EnrolmentIdentifier("IRAgentReference", "ABC123")), state)

  private def run(connector: AuthConnector)(assertions: (FrontendAppConfig, Future[play.api.mvc.Result]) => Any): Unit = {
    val application = applicationBuilder(userAnswers = None).build()
    running(application) {
      val bodyParsers = application.injector.instanceOf[BodyParsers.Default]
      val appConfig   = application.injector.instanceOf[FrontendAppConfig]
      val action      = new AuthenticatedAnyServiceIdentifierAction(connector, appConfig, bodyParsers)
      assertions(appConfig, new Harness(action).onPageLoad()(FakeRequest()))
    }
  }

  private def allowed(connector: AuthConnector): Unit =
    run(connector) { (_, result) => status(result) mustBe OK }

  private def unauthorised(connector: AuthConnector): Unit =
    run(connector) { (_, result) =>
      status(result) mustBe SEE_OTHER
      redirectLocation(result).value mustBe routes.UnauthorisedController.onPageLoad().url
    }

  "Any Service Identifier Action" - {

    "must let in an organisation with an activated HMRC-CIS-ORG enrolment" in {
      allowed(new FakeSucceedingAuthConnector(Some("id"), Set(enrolment("HMRC-CIS-ORG")), Some(AffinityGroup.Organisation)))
    }

    "must let in an organisation with an activated IR-PAYE enrolment" in {
      allowed(new FakeSucceedingAuthConnector(Some("id"), Set(enrolment("IR-PAYE")), Some(AffinityGroup.Organisation)))
    }

    "must let in an agent with an activated IR-PAYE-AGENT enrolment" in {
      allowed(new FakeSucceedingAuthConnector(Some("id"), Set(irPayeAgent()), Some(AffinityGroup.Agent)))
    }

    "must send an organisation with no CIS or PAYE enrolment to unauthorised" in {
      unauthorised(new FakeSucceedingAuthConnector(Some("id"), Set.empty, Some(AffinityGroup.Organisation)))
    }

    "must send an organisation with an inactive enrolment to unauthorised" in {
      unauthorised(new FakeSucceedingAuthConnector(Some("id"), Set(enrolment("IR-PAYE", state = "Inactive")), Some(AffinityGroup.Organisation)))
    }

    "must send an agent with no IR-PAYE-AGENT enrolment to unauthorised" in {
      unauthorised(new FakeSucceedingAuthConnector(Some("id"), Set.empty, Some(AffinityGroup.Agent)))
    }

    "must send an individual to unauthorised" in {
      unauthorised(new FakeSucceedingAuthConnector(Some("id"), Set(enrolment("IR-PAYE")), Some(AffinityGroup.Individual)))
    }

    "when the user hasn't logged in must redirect to log in" in {
      run(new FakeFailingAuthConnector(new MissingBearerToken)) { (appConfig, result) =>
        status(result) mustBe SEE_OTHER
        redirectLocation(result).value must startWith(appConfig.loginUrl)
      }
    }

    "when auth fails with an authorisation exception must redirect to unauthorised" in {
      unauthorised(new FakeFailingAuthConnector(new InsufficientEnrolments))
    }
  }
}
