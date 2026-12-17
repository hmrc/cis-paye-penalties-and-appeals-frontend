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

package controllers.splitter

import base.SpecBase
import config.FrontendAppConfig
import connectors.RateLimitedAllowListConnector
import models.requests.SplitterRequest
import org.mockito.ArgumentMatchers.{any, eq as eqTo}
import org.mockito.Mockito.{never, reset, verify, when}
import org.scalatestplus.mockito.MockitoSugar
import play.api.test.FakeRequest
import uk.gov.hmrc.http.HeaderCarrier

import scala.concurrent.{ExecutionContext, Future}

class SplitterAllowListSpec extends SpecBase with MockitoSugar {

  implicit val hc: HeaderCarrier    = HeaderCarrier()
  implicit val ec: ExecutionContext = scala.concurrent.ExecutionContext.Implicits.global

  private val mockConfig    = mock[FrontendAppConfig]
  private val mockConnector = mock[RateLimitedAllowListConnector]

  private class TestAllowList extends SplitterAllowList {
    override protected val config: FrontendAppConfig                                    = mockConfig
    override protected val rateLimitedAllowListConnector: RateLimitedAllowListConnector = mockConnector

    def check[A](request: SplitterRequest[A]): Future[Boolean] = checkAllowList(request)
  }

  private val underTest = new TestAllowList

  private def setUp(useAllowList: Boolean): Unit = {
    reset(mockConfig, mockConnector)
    when(mockConfig.useRateLimitedAllowList).thenReturn(useAllowList)
    when(mockConfig.splitterServiceName).thenReturn("service")
    when(mockConfig.splitterAllowListName).thenReturn("list")
  }

  private val identified   = SplitterRequest(FakeRequest(), Some("100/AB123"))
  private val unidentified = SplitterRequest(FakeRequest(), None)

  "SplitterAllowList.checkAllowList" - {

    "must return false without calling the connector when the allow list is switched off" in {
      setUp(useAllowList = false)

      underTest.check(identified).futureValue mustBe false
      verify(mockConnector, never()).checkAllowList(any(), any(), any())(using any())
    }

    "must return false without calling the connector when there is no identifier" in {
      setUp(useAllowList = true)

      underTest.check(unidentified).futureValue mustBe false
      verify(mockConnector, never()).checkAllowList(any(), any(), any())(using any())
    }

    "must check the identifier with the configured service and allow list names" in {
      setUp(useAllowList = true)
      when(mockConnector.checkAllowList(eqTo("service"), eqTo("list"), eqTo("100/AB123"))(using any()))
        .thenReturn(Future.successful(true))

      underTest.check(identified).futureValue mustBe true
    }

    "must return false when the user is not on the allow list" in {
      setUp(useAllowList = true)
      when(mockConnector.checkAllowList(any(), any(), any())(using any())).thenReturn(Future.successful(false))

      underTest.check(identified).futureValue mustBe false
    }

    "must return false, so the user stays on legacy, when the allow list call fails" in {
      setUp(useAllowList = true)
      when(mockConnector.checkAllowList(any(), any(), any())(using any())).thenReturn(Future.failed(new RuntimeException("boom")))

      underTest.check(identified).futureValue mustBe false
    }
  }
}
