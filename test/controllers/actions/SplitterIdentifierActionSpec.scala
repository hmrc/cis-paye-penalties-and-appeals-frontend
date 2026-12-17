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
import models.requests.SplitterRequest
import play.api.mvc.{Action, AnyContent, BodyParsers}
import play.api.test.FakeRequest
import play.api.test.Helpers.*
import uk.gov.hmrc.auth.core.*

import scala.concurrent.ExecutionContext.Implicits.global

class SplitterIdentifierActionSpec extends SpecBase {

  class Harness(authAction: OptionalIdentifierAction) {
    def onPageLoad(): Action[AnyContent] = authAction { (request: SplitterRequest[AnyContent]) =>
      play.api.mvc.Results.Ok(request.identifier.getOrElse("none"))
    }
  }

  private val agentEnrolment = Enrolment("IR-PAYE-AGENT", Seq(EnrolmentIdentifier("IRAgentReference", "ABC123")), "Activated")
  private val cisEnrolment   = Enrolment("HMRC-CIS-ORG", Seq(EnrolmentIdentifier("TaxOfficeNumber", "754"), EnrolmentIdentifier("TaxOfficeReference", "EZ00100")), "Activated")
  private val payeEnrolment  = Enrolment("IR-PAYE", Seq(EnrolmentIdentifier("TaxOfficeNumber", "123"), EnrolmentIdentifier("TaxOfficeReference", "AB456")), "Activated")

  private def identifierFor(connector: AuthConnector): String = {
    val application = applicationBuilder(userAnswers = None).build()
    running(application) {
      val bodyParsers = application.injector.instanceOf[BodyParsers.Default]
      val action      = new AuthenticatedSplitterIdentifierAction(connector, bodyParsers)
      val result      = new Harness(action).onPageLoad()(FakeRequest(GET, "/pas/cis/org/754/EZ00100/appeal"))
      status(result) mustBe OK
      contentAsString(result)
    }
  }

  "Splitter Identifier Action" - {

    "must use the agent reference for an agent with an activated IR-PAYE-AGENT enrolment" in {
      identifierFor(new FakeSucceedingAuthConnector(Some("id"), Set(agentEnrolment), Some(AffinityGroup.Agent))) mustBe "ABC123"
    }

    "must have no identifier for an agent with no IR-PAYE-AGENT enrolment" in {
      identifierFor(new FakeSucceedingAuthConnector(Some("id"), Set.empty, Some(AffinityGroup.Agent))) mustBe "none"
    }

    "must use office and reference for an organisation with a CIS enrolment" in {
      identifierFor(new FakeSucceedingAuthConnector(Some("id"), Set(cisEnrolment), Some(AffinityGroup.Organisation))) mustBe "754/EZ00100"
    }

    "must use office and reference for an organisation with a PAYE employer enrolment" in {
      identifierFor(new FakeSucceedingAuthConnector(Some("id"), Set(payeEnrolment), Some(AffinityGroup.Organisation))) mustBe "123/AB456"
    }

    "must have no identifier for an organisation with no CIS or PAYE enrolment" in {
      identifierFor(new FakeSucceedingAuthConnector(Some("id"), Set.empty, Some(AffinityGroup.Organisation))) mustBe "none"
    }

    "must have no identifier for an individual" in {
      identifierFor(new FakeSucceedingAuthConnector(Some("id"), Set(cisEnrolment), Some(AffinityGroup.Individual))) mustBe "none"
    }

    "must have no identifier when the user isn't signed in" in {
      identifierFor(new FakeFailingAuthConnector(new MissingBearerToken)) mustBe "none"
    }

    "must have no identifier when auth fails with an authorisation exception" in {
      identifierFor(new FakeFailingAuthConnector(new InsufficientEnrolments)) mustBe "none"
    }
  }
}
