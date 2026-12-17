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

package connectors

import base.SpecBase
import models.AllowListCheckResponse
import org.mockito.ArgumentMatchers.any
import org.mockito.Mockito.*
import org.scalatestplus.mockito.MockitoSugar
import uk.gov.hmrc.http.HeaderCarrier
import uk.gov.hmrc.http.client.{HttpClientV2, RequestBuilder}
import uk.gov.hmrc.play.bootstrap.config.ServicesConfig

import scala.concurrent.{ExecutionContext, Future}

class RateLimitedAllowListConnectorSpec extends SpecBase with MockitoSugar {

  implicit val hc: HeaderCarrier    = HeaderCarrier()
  implicit val ec: ExecutionContext = scala.concurrent.ExecutionContext.Implicits.global

  private def connectorReturning(result: Future[AllowListCheckResponse]): RateLimitedAllowListConnector = {
    val mockHttpClient     = mock[HttpClientV2]
    val mockConfig         = mock[ServicesConfig]
    val mockRequestBuilder = mock[RequestBuilder]

    when(mockConfig.baseUrl("rate-limited-allow-list")).thenReturn("http://localhost:9091")
    when(mockHttpClient.post(any())(any())).thenReturn(mockRequestBuilder)
    when(mockRequestBuilder.withBody(any())(any(), any(), any())).thenReturn(mockRequestBuilder)
    when(mockRequestBuilder.execute[AllowListCheckResponse](any(), any())).thenReturn(result)

    new RateLimitedAllowListConnector(mockHttpClient, mockConfig)
  }

  "RateLimitedAllowListConnector.checkAllowList" - {

    "must return true when the identifier is included" in {
      val connector = connectorReturning(Future.successful(AllowListCheckResponse(included = true)))

      connector.checkAllowList("service", "list", "100/AB123").futureValue mustBe true
    }

    "must return false when the identifier is not included" in {
      val connector = connectorReturning(Future.successful(AllowListCheckResponse(included = false)))

      connector.checkAllowList("service", "list", "100/AB123").futureValue mustBe false
    }

    "must fail when the call fails" in {
      val error     = new RuntimeException("boom")
      val connector = connectorReturning(Future.failed(error))

      whenReady(connector.checkAllowList("service", "list", "100/AB123").failed) { exception =>
        exception mustBe error
      }
    }
  }
}
