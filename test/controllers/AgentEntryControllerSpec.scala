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

package controllers

import base.SpecBase
import controllers.actions.{AgentAuthorisationGuard, EntryIdentifierAction, FakeEntryIdentifierAction}
import models.{AgentClient, EmployerReference, Service, UserAnswers}
import org.mockito.ArgumentCaptor
import org.mockito.ArgumentMatchers.{any, eq as eqTo}
import org.mockito.Mockito.{never, reset, verify, when}
import org.scalatestplus.mockito.MockitoSugar
import play.api.inject.bind
import play.api.mvc.Results.Redirect
import play.api.test.FakeRequest
import play.api.test.Helpers.*
import repositories.SessionRepository

import scala.concurrent.Future

class AgentEntryControllerSpec extends SpecBase with MockitoSugar {

  private val guard             = mock[AgentAuthorisationGuard]
  private val sessionRepository = mock[SessionRepository]

  private def application(isAgent: Boolean) = {
    reset(guard, sessionRepository)
    when(sessionRepository.set(any())) thenReturn Future.successful(true)
    applicationBuilder(userAnswers = None)
      .overrides(
        bind[EntryIdentifierAction].toInstance(new FakeEntryIdentifierAction(play.api.test.Helpers.stubControllerComponents().parsers, isAgent)),
        bind[AgentAuthorisationGuard].toInstance(guard),
        bind[SessionRepository].toInstance(sessionRepository)
      ).build()
  }

  private val unauthorisedUrl = routes.UnauthorisedController.onPageLoad().url
  private val problemUrl      = routes.JourneyRecoveryController.onPageLoad().url

  "Agent Entry Controller" - {

    "when an agent is authorised for a CIS client" - {

      "must store the client against a new session id and redirect to the CIS penalties page with it" in {
        val app = application(isAgent = true)
        when(guard.checkCisAgent(eqTo("754"), eqTo("EZ00100"))(any())) thenReturn Future.successful(Right(()))

        running(app) {
          val result = app.injector.instanceOf[AgentEntryController].cis("754", "EZ00100")(FakeRequest(GET, "/"))

          status(result) mustBe SEE_OTHER

          val captor = ArgumentCaptor.forClass(classOf[UserAnswers])
          verify(sessionRepository).set(captor.capture())
          val saved = captor.getValue

          saved.id must not be "id"
          saved.agent mustBe Some(AgentClient("id", Service.Cis.root, EmployerReference("754", "EZ00100")))

          redirectLocation(result).value mustBe controllers.pas.routes.AppealablePenaltiesController.onPageLoad(Service.Cis, Some(saved.id), Some(1)).url
        }
      }

      "must use a different session id for each visit" in {
        val app = application(isAgent = true)
        when(guard.checkCisAgent(eqTo("754"), eqTo("EZ00100"))(any())) thenReturn Future.successful(Right(()))

        running(app) {
          val controller = app.injector.instanceOf[AgentEntryController]
          status(controller.cis("754", "EZ00100")(FakeRequest(GET, "/"))) mustBe SEE_OTHER
          status(controller.cis("754", "EZ00100")(FakeRequest(GET, "/"))) mustBe SEE_OTHER

          val captor = ArgumentCaptor.forClass(classOf[UserAnswers])
          verify(sessionRepository, org.mockito.Mockito.times(2)).set(captor.capture())
          captor.getAllValues.get(0).id must not be captor.getAllValues.get(1).id
        }
      }
    }

    "when an agent is authorised for a PAYE client" - {

      "must run the PAYE guard and redirect to the PAYE penalties page" in {
        val app = application(isAgent = true)
        when(guard.checkPayeAgent(eqTo("754"), eqTo("EZ00100"))(any())) thenReturn Future.successful(Right(()))

        running(app) {
          val result = app.injector.instanceOf[AgentEntryController].paye("754", "EZ00100")(FakeRequest(GET, "/"))

          status(result) mustBe SEE_OTHER
          val captor = ArgumentCaptor.forClass(classOf[UserAnswers])
          verify(sessionRepository).set(captor.capture())
          val saved = captor.getValue

          saved.agent.value.service mustBe Service.Paye.root
          redirectLocation(result).value mustBe controllers.pas.routes.AppealablePenaltiesController.onPageLoad(Service.Paye, Some(saved.id), Some(1)).url
        }
      }
    }

    "when the guard does not authorise the agent" - {

      "must send them where the guard says and store nothing" in {
        val app = application(isAgent = true)
        when(guard.checkCisAgent(eqTo("754"), eqTo("EZ00100"))(any())) thenReturn Future.successful(Left(Redirect(unauthorisedUrl)))

        running(app) {
          val result = app.injector.instanceOf[AgentEntryController].cis("754", "EZ00100")(FakeRequest(GET, "/"))

          status(result) mustBe SEE_OTHER
          redirectLocation(result).value mustBe unauthorisedUrl
          verify(sessionRepository, never()).set(any())
        }
      }
    }

    "when the office number is not 3 digits" - {

      "must go to the error page without calling the backend" in {
        val app = application(isAgent = true)

        running(app) {
          val result = route(app, FakeRequest(GET, routes.AgentEntryController.cis("75", "EZ00100").url)).value

          status(result) mustBe SEE_OTHER
          redirectLocation(result).value mustBe problemUrl
          verify(guard, never()).checkCisAgent(any(), any())(any())
        }
      }
    }

    "when the reference is blank" - {

      "must go to the error page without calling the backend" in {
        val app = application(isAgent = true)

        running(app) {
          val result = route(app, FakeRequest(GET, routes.AgentEntryController.cis("754", " ").url)).value

          status(result) mustBe SEE_OTHER
          redirectLocation(result).value mustBe problemUrl
          verify(guard, never()).checkCisAgent(any(), any())(any())
        }
      }
    }

    "when the user is not an agent" - {

      "must redirect to their service root without calling the guard" in {
        val app = application(isAgent = false)

        running(app) {
          val result = app.injector.instanceOf[AgentEntryController].paye("754", "EZ00100")(FakeRequest(GET, "/"))

          status(result) mustBe SEE_OTHER
          redirectLocation(result).value mustBe routes.IndexController.onPageLoad(Service.Paye).url
          verify(guard, never()).checkPayeAgent(any(), any())(any())
        }
      }
    }
  }
}
