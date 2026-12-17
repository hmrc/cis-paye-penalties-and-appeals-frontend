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
import models.{AgentClient, EmployerReference, Service, UserAnswers}
import org.mockito.ArgumentMatchers.any
import org.mockito.Mockito.{mock, when}
import play.api.mvc.{Action, AnyContent, BodyParsers, Results}
import play.api.test.FakeRequest
import play.api.test.Helpers.*
import repositories.SessionRepository
import uk.gov.hmrc.auth.core.*

import scala.concurrent.ExecutionContext.Implicits.global
import scala.concurrent.Future

/** An agent has no CIS or PAYE enrolment, so the identifier takes the client from the record the sid in the url points at. */
class AgentClientIdentifierSpec extends SpecBase {

  private val client = EmployerReference("754", "EZ00100")
  private val sid    = "5f0c7b0e-3c1d-4f43-9a8e-2d1b6c7a9e10"

  private val agentEnrolment = Enrolment("IR-PAYE-AGENT", Seq(EnrolmentIdentifier("IRAgentReference", "ABC123")), "Activated")

  class Harness(authAction: IdentifierAction) {
    def onPageLoad(): Action[AnyContent] = authAction { request =>
      Results.Ok(s"${request.employerReference}|${request.isAgent}|${request.sessionId.getOrElse("")}")
    }
  }

  private def agentConnector = new FakeSucceedingAuthConnector(Some("id"), Set(agentEnrolment), Some(AffinityGroup.Agent))

  private def record(agentId: String = "id", service: Service = Service.Cis): UserAnswers =
    UserAnswers(id = sid, agent = Some(AgentClient(agentId, service.root, client)))

  private def run(connector: AuthConnector, stored: Option[UserAnswers], url: String)(assertions: Future[play.api.mvc.Result] => Any): Unit = {
    val repository = mock(classOf[SessionRepository])
    when(repository.get(any[String])) thenReturn Future.successful(stored)

    val application = applicationBuilder(userAnswers = None).build()
    running(application) {
      val bodyParsers = application.injector.instanceOf[BodyParsers.Default]
      val appConfig   = application.injector.instanceOf[FrontendAppConfig]
      val action      = new AuthenticatedIdentifierAction(connector, appConfig, bodyParsers, repository)
      assertions(new Harness(action).onPageLoad()(FakeRequest(GET, url)))
    }
  }

  private def unauthorised(result: Future[play.api.mvc.Result]): Unit = {
    status(result) mustBe SEE_OTHER
    redirectLocation(result).value mustBe routes.UnauthorisedController.onPageLoad().url
  }

  "An agent on the CIS root" - {

    "must get the client, the agent flag and the session id from the record the sid points at" in {
      run(agentConnector, Some(record()), s"/?sid=$sid") { result =>
        status(result) mustBe OK
        contentAsString(result) mustBe s"$client|true|$sid"
      }
    }

    "must go to unauthorised when there is no sid" in {
      run(agentConnector, Some(record()), "/") { result => unauthorised(result) }
    }

    "must go to unauthorised when the sid is not a valid id" in {
      run(agentConnector, Some(record()), "/?sid=not-a-uuid") { result => unauthorised(result) }
      run(agentConnector, Some(record()), "/?sid=") { result => unauthorised(result) }
    }

    "must go to unauthorised when no record exists for the sid" in {
      run(agentConnector, None, s"/?sid=$sid") { result => unauthorised(result) }
    }

    "must go to unauthorised when the record belongs to a different agent" in {
      run(agentConnector, Some(record(agentId = "someone-else")), s"/?sid=$sid") { result => unauthorised(result) }
    }

    "must go to unauthorised when the record was created for the PAYE service" in {
      run(agentConnector, Some(record(service = Service.Paye)), s"/?sid=$sid") { result => unauthorised(result) }
    }

    "must go to unauthorised when the record has no agent client" in {
      run(agentConnector, Some(UserAnswers(id = sid)), s"/?sid=$sid") { result => unauthorised(result) }
    }

    "must go to unauthorised without an activated IR-PAYE-AGENT enrolment" in {
      val connector = new FakeSucceedingAuthConnector(Some("id"), Set.empty, Some(AffinityGroup.Agent))

      run(connector, Some(record()), s"/?sid=$sid") { result => unauthorised(result) }
    }
  }
}
