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
import controllers.routes
import models.{AgentAuthoriseRequest, AgentAuthoriseResponse}
import org.mockito.ArgumentMatchers.{any, eq as eqTo}
import org.mockito.Mockito.when
import org.scalatestplus.mockito.MockitoSugar
import play.api.test.Helpers.*
import services.ClientListService
import uk.gov.hmrc.http.{HeaderCarrier, UpstreamErrorResponse}

import scala.concurrent.ExecutionContext.Implicits.global
import scala.concurrent.Future

class AgentAuthorisationGuardSpec extends SpecBase with MockitoSugar {

  implicit val hc: HeaderCarrier = HeaderCarrier()

  private val request = AgentAuthoriseRequest("754", "EZ00100")

  private def guardReturning(result: Future[AgentAuthoriseResponse]): AgentAuthorisationGuard = {
    val service = mock[ClientListService]
    when(service.authoriseCisAgent(eqTo(request))(any())).thenReturn(result)
    new AgentAuthorisationGuard(service)
  }

  private def payeGuardReturning(result: Future[AgentAuthoriseResponse]): AgentAuthorisationGuard = {
    val service = mock[ClientListService]
    when(service.authorisePayeAgent(eqTo(request))(any())).thenReturn(result)
    new AgentAuthorisationGuard(service)
  }

  private val unauthorisedUrl = routes.UnauthorisedController.onPageLoad().url
  private val problemUrl      = routes.JourneyRecoveryController.onPageLoad().url

  "AgentAuthorisationGuard.checkCisAgent" - {

    "must return Right when the agent is authorised" in {
      val guard = guardReturning(Future.successful(AgentAuthoriseResponse(authorised = true)))

      guard.checkCisAgent("754", "EZ00100").futureValue mustBe Right(())
    }

    "must redirect to unauthorised for Failed, InProgress and InitiateDownload" in {
      Seq("Failed", "InProgress", "InitiateDownload").foreach { reason =>
        val guard = guardReturning(Future.successful(AgentAuthoriseResponse(authorised = false, reason = Some(reason))))

        val result = guard.checkCisAgent("754", "EZ00100").futureValue
        result.left.toOption.map(r => r.header.headers("Location")) mustBe Some(unauthorisedUrl)
      }
    }

    "must redirect to there-is-a-problem for NoClientRelationship" in {
      val guard = guardReturning(Future.successful(AgentAuthoriseResponse(authorised = false, reason = Some("NoClientRelationship"))))

      val result = guard.checkCisAgent("754", "EZ00100").futureValue
      result.left.toOption.map(r => r.header.headers("Location")) mustBe Some(problemUrl)
    }

    "must redirect to unauthorised when not authorised with no reason" in {
      val guard = guardReturning(Future.successful(AgentAuthoriseResponse(authorised = false)))

      val result = guard.checkCisAgent("754", "EZ00100").futureValue
      result.left.toOption.map(r => r.header.headers("Location")) mustBe Some(unauthorisedUrl)
    }

    "must redirect to unauthorised when the backend returns 403" in {
      val guard = guardReturning(Future.failed(UpstreamErrorResponse("Forbidden", 403)))

      val result = guard.checkCisAgent("754", "EZ00100").futureValue
      result.left.toOption.map(r => r.header.headers("Location")) mustBe Some(unauthorisedUrl)
    }

    "must redirect to there-is-a-problem when the backend returns 500" in {
      val guard = guardReturning(Future.failed(UpstreamErrorResponse("Server error", 500)))

      val result = guard.checkCisAgent("754", "EZ00100").futureValue
      result.left.toOption.map(r => r.header.headers("Location")) mustBe Some(problemUrl)
    }

    "must redirect to there-is-a-problem on any other failure" in {
      val guard = guardReturning(Future.failed(new RuntimeException("boom")))

      val result = guard.checkCisAgent("754", "EZ00100").futureValue
      result.left.toOption.map(r => r.header.headers("Location")) mustBe Some(problemUrl)
    }
  }

  "AgentAuthorisationGuard.checkPayeAgent" - {

    def location(result: Either[play.api.mvc.Result, Unit]): Option[String] =
      result.left.toOption.map(r => r.header.headers("Location"))

    "must return Right when the agent is authorised" in {
      val guard = payeGuardReturning(Future.successful(AgentAuthoriseResponse(authorised = true)))

      guard.checkPayeAgent("754", "EZ00100").futureValue mustBe Right(())
    }

    "must redirect to unauthorised when not authorised, whatever the reason" in {
      Seq(Some("Failed"), Some("InProgress"), Some("InitiateDownload"), Some("NoClientRelationship"), None).foreach { reason =>
        val guard = payeGuardReturning(Future.successful(AgentAuthoriseResponse(authorised = false, reason = reason)))

        location(guard.checkPayeAgent("754", "EZ00100").futureValue) mustBe Some(unauthorisedUrl)
      }
    }

    "must redirect to unauthorised when the backend returns 403" in {
      val guard = payeGuardReturning(Future.failed(UpstreamErrorResponse("Forbidden", 403)))

      location(guard.checkPayeAgent("754", "EZ00100").futureValue) mustBe Some(unauthorisedUrl)
    }

    "must redirect to there-is-a-problem when the backend returns 400 or 500" in {
      Seq(400, 500).foreach { status =>
        val guard = payeGuardReturning(Future.failed(UpstreamErrorResponse("Error", status)))

        location(guard.checkPayeAgent("754", "EZ00100").futureValue) mustBe Some(problemUrl)
      }
    }

    "must redirect to there-is-a-problem on any other failure" in {
      val guard = payeGuardReturning(Future.failed(new RuntimeException("boom")))

      location(guard.checkPayeAgent("754", "EZ00100").futureValue) mustBe Some(problemUrl)
    }
  }
}
