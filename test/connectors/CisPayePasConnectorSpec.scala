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
import models.*
import org.mockito.ArgumentMatchers.any
import org.mockito.Mockito.*
import org.scalatestplus.mockito.MockitoSugar
import play.api.test.FakeRequest
import uk.gov.hmrc.http.client.{HttpClientV2, RequestBuilder}
import uk.gov.hmrc.http.HeaderCarrier
import uk.gov.hmrc.play.bootstrap.config.ServicesConfig

import java.time.LocalDate
import scala.concurrent.{ExecutionContext, Future}

class CisPayePasConnectorSpec extends SpecBase with MockitoSugar {

  implicit val hc: HeaderCarrier = HeaderCarrier()
  implicit val ec: ExecutionContext = scala.concurrent.ExecutionContext.Implicits.global
  implicit val request: FakeRequest[_] = FakeRequest()

  private val testBackendUrl = "http://localhost:9001"

  "CisPayePasConnector" - {

    // CIS
    "createCisAppeal" - {

      "must return CreateAppealResponse when request is successful" in {
        val mockHttpClient = mock[HttpClientV2]
        val mockConfig = mock[ServicesConfig]
        val mockRequestBuilder = mock[RequestBuilder]
        val testRequest = CreateAppealRequest(penaltyId = 1)
        val expectedResult = CreateAppealResponse(true)

        when(mockConfig.baseUrl("cis-paye-penalties-and-appeals")).thenReturn(testBackendUrl)
        when(mockHttpClient.post(any())(any())).thenReturn(mockRequestBuilder)
        when(mockRequestBuilder.withBody(any())(any(), any(), any())).thenReturn(mockRequestBuilder)
        when(mockRequestBuilder.execute[Either[uk.gov.hmrc.http.UpstreamErrorResponse, CreateAppealResponse]](any(), any()))
          .thenReturn(Future.successful(Right(expectedResult)))

        val connector = new CisPayePasConnector(mockHttpClient, mockConfig)
        val result = connector.createCisAppeal(testRequest).futureValue

        result mustBe expectedResult
        result.created mustBe true
      }

      "must handle Left response with UpstreamErrorResponse" in {
        val mockHttpClient = mock[HttpClientV2]
        val mockConfig = mock[ServicesConfig]
        val mockRequestBuilder = mock[RequestBuilder]
        val testRequest = CreateAppealRequest(penaltyId = 1)

        val upstreamError = uk.gov.hmrc.http.UpstreamErrorResponse("Bad Request", 400)

        when(mockConfig.baseUrl("cis-paye-penalties-and-appeals")).thenReturn(testBackendUrl)
        when(mockHttpClient.post(any())(any())).thenReturn(mockRequestBuilder)
        when(mockRequestBuilder.withBody(any())(any(), any(), any())).thenReturn(mockRequestBuilder)
        when(mockRequestBuilder.execute[Either[uk.gov.hmrc.http.UpstreamErrorResponse, CreateAppealResponse]](any(), any()))
          .thenReturn(Future.successful(Left(upstreamError)))

        val connector = new CisPayePasConnector(mockHttpClient, mockConfig)

        whenReady(connector.createCisAppeal(testRequest).failed) { exception =>
          exception mustBe upstreamError
        }
      }

      "must handle general exceptions" in {
        val mockHttpClient = mock[HttpClientV2]
        val mockConfig = mock[ServicesConfig]
        val mockRequestBuilder = mock[RequestBuilder]
        val testRequest = CreateAppealRequest(penaltyId = 1)
        val runtimeException = new RuntimeException("Connection failed")

        when(mockConfig.baseUrl("cis-paye-penalties-and-appeals")).thenReturn(testBackendUrl)
        when(mockHttpClient.post(any())(any())).thenReturn(mockRequestBuilder)
        when(mockRequestBuilder.withBody(any())(any(), any(), any())).thenReturn(mockRequestBuilder)
        when(mockRequestBuilder.execute[Either[uk.gov.hmrc.http.UpstreamErrorResponse, CreateAppealResponse]](any(), any()))
          .thenReturn(Future.failed(runtimeException))

        val connector = new CisPayePasConnector(mockHttpClient, mockConfig)

        whenReady(connector.createCisAppeal(testRequest).failed) { exception =>
          exception mustBe a[RuntimeException]
          exception.getMessage mustBe "Connection failed"
        }
      }

      "must pass implicit HeaderCarrier to http client" in {
        val mockHttpClient = mock[HttpClientV2]
        val mockConfig = mock[ServicesConfig]
        val mockRequestBuilder = mock[RequestBuilder]
        val customHc = HeaderCarrier(sessionId = Some(uk.gov.hmrc.http.SessionId("test-session")))
        val testRequest = CreateAppealRequest(penaltyId = 1)
        val expectedResult = CreateAppealResponse(created = true)

        when(mockConfig.baseUrl("cis-paye-penalties-and-appeals")).thenReturn(testBackendUrl)
        when(mockHttpClient.post(any())(any())).thenReturn(mockRequestBuilder)
        when(mockRequestBuilder.withBody(any())(any(), any(), any())).thenReturn(mockRequestBuilder)
        when(mockRequestBuilder.execute[Either[uk.gov.hmrc.http.UpstreamErrorResponse, CreateAppealResponse]](any(), any()))
          .thenReturn(Future.successful(Right(expectedResult)))

        val connector = new CisPayePasConnector(mockHttpClient, mockConfig)
        connector.createCisAppeal(testRequest)(customHc).futureValue

        verify(mockHttpClient, times(1)).post(any())(any())
      }
    }

    "getCisAppealablePenalties" - {

      val testRequest = GetAppealablePenaltiesRequest(
        hmrcOfficeNumber = "123",
        schemeReferenceNumber = "AB456",
        startRow = 1L,
        endRow = 10L
      )

      val expectedResponse = GetAppealablePenaltiesResponse(
        total = 2,
        appealablePenalties = List(
          GetAppealablePenaltyItem(
            penaltyId = 10001,
            issueDate = LocalDate.of(2023, 1, 1),
            taxPeriodEndDate = LocalDate.of(2023, 4, 1),
            penaltyType = "CIS03",
            penaltyAmount = BigDecimal(999.23)
          ),
          GetAppealablePenaltyItem(
            penaltyId = 10002,
            issueDate = LocalDate.of(2023, 1, 1),
            taxPeriodEndDate = LocalDate.of(2023, 4, 1),
            penaltyType = "CIS03",
            penaltyAmount = BigDecimal(999.23)
          )
        )
      )

      "must return GetCisAppealablePenaltiesResponse when request is successful" in {
        val mockHttpClient = mock[HttpClientV2]
        val mockConfig = mock[ServicesConfig]
        val mockRequestBuilder = mock[RequestBuilder]

        when(mockConfig.baseUrl("cis-paye-penalties-and-appeals")).thenReturn(testBackendUrl)
        when(mockHttpClient.post(any())(any())).thenReturn(mockRequestBuilder)
        when(mockRequestBuilder.withBody(any())(any(), any(), any())).thenReturn(mockRequestBuilder)
        when(mockRequestBuilder.execute[Either[uk.gov.hmrc.http.UpstreamErrorResponse, GetAppealablePenaltiesResponse]](any(), any()))
          .thenReturn(Future.successful(Right(expectedResponse)))

        val connector = new CisPayePasConnector(mockHttpClient, mockConfig)
        val result = connector.getCisAppealablePenalties(testRequest).futureValue

        result mustBe expectedResponse
        result mustBe a[GetAppealablePenaltiesResponse]
      }

      "must handle Left response with UpstreamErrorResponse" in {
        val mockHttpClient = mock[HttpClientV2]
        val mockConfig = mock[ServicesConfig]
        val mockRequestBuilder = mock[RequestBuilder]

        val upstreamError = uk.gov.hmrc.http.UpstreamErrorResponse("Bad Request", 400)

        when(mockConfig.baseUrl("cis-paye-penalties-and-appeals")).thenReturn(testBackendUrl)
        when(mockHttpClient.post(any())(any())).thenReturn(mockRequestBuilder)
        when(mockRequestBuilder.withBody(any())(any(), any(), any())).thenReturn(mockRequestBuilder)
        when(mockRequestBuilder.execute[Either[uk.gov.hmrc.http.UpstreamErrorResponse, GetAppealablePenaltiesResponse]](any(), any()))
          .thenReturn(Future.successful(Left(upstreamError)))

        val connector = new CisPayePasConnector(mockHttpClient, mockConfig)

        whenReady(connector.getCisAppealablePenalties(testRequest).failed) { exception =>
          exception mustBe upstreamError
        }
      }

      "must handle general exceptions" in {
        val mockHttpClient = mock[HttpClientV2]
        val mockConfig = mock[ServicesConfig]
        val mockRequestBuilder = mock[RequestBuilder]
        val runtimeException = new RuntimeException("Connection failed")

        when(mockConfig.baseUrl("cis-paye-penalties-and-appeals")).thenReturn(testBackendUrl)
        when(mockHttpClient.post(any())(any())).thenReturn(mockRequestBuilder)
        when(mockRequestBuilder.withBody(any())(any(), any(), any())).thenReturn(mockRequestBuilder)
        when(mockRequestBuilder.execute[Either[uk.gov.hmrc.http.UpstreamErrorResponse, GetAppealablePenaltiesResponse]](any(), any()))
          .thenReturn(Future.failed(runtimeException))

        val connector = new CisPayePasConnector(mockHttpClient, mockConfig)

        whenReady(connector.getCisAppealablePenalties(testRequest).failed) { exception =>
          exception mustBe a[RuntimeException]
          exception.getMessage mustBe "Connection failed"
        }
      }

      "must pass implicit HeaderCarrier to http client" in {
        val mockHttpClient = mock[HttpClientV2]
        val mockConfig = mock[ServicesConfig]
        val mockRequestBuilder = mock[RequestBuilder]
        val customHc = HeaderCarrier(sessionId = Some(uk.gov.hmrc.http.SessionId("test-session")))

        when(mockConfig.baseUrl("cis-paye-penalties-and-appeals")).thenReturn(testBackendUrl)
        when(mockHttpClient.post(any())(any())).thenReturn(mockRequestBuilder)
        when(mockRequestBuilder.withBody(any())(any(), any(), any())).thenReturn(mockRequestBuilder)
        when(mockRequestBuilder.execute[Either[uk.gov.hmrc.http.UpstreamErrorResponse, GetAppealablePenaltiesResponse]](any(), any()))
          .thenReturn(Future.successful(Right(expectedResponse)))

        val connector = new CisPayePasConnector(mockHttpClient, mockConfig)
        connector.getCisAppealablePenalties(testRequest)(customHc).futureValue

        verify(mockHttpClient, times(1)).post(any())(any())
      }
    }

    "getCisAppealablePenalty" - {

      val testRequest = GetAppealablePenaltyRequest(
        penaltyId = 1L,
        hmrcOfficeNumber = "840123",
        schemeReferenceNumber = "098345"
      )

      "must return GetCisAppealablePenaltyResponse when request is successful" in {
        val mockHttpClient = mock[HttpClientV2]
        val mockConfig = mock[ServicesConfig]
        val mockRequestBuilder = mock[RequestBuilder]
        val expectedResult = GetAppealablePenaltyResponse(
          issueDate = LocalDate.of(2023, 1, 1),
          taxPeriodEndDate = LocalDate.of(2023, 4, 1),
          penaltyType = "CIS003",
          penaltyAmount = BigDecimal("999.23")
        )

        when(mockConfig.baseUrl("cis-paye-penalties-and-appeals")).thenReturn(testBackendUrl)
        when(mockHttpClient.post(any())(any())).thenReturn(mockRequestBuilder)
        when(mockRequestBuilder.withBody(any())(any(), any(), any())).thenReturn(mockRequestBuilder)
        when(mockRequestBuilder.execute[Either[uk.gov.hmrc.http.UpstreamErrorResponse, GetAppealablePenaltyResponse]](any(), any()))
          .thenReturn(Future.successful(Right(expectedResult)))

        val connector = new CisPayePasConnector(mockHttpClient, mockConfig)
        val result = connector.getCisAppealablePenalty(testRequest).futureValue

        result mustBe expectedResult
        result.issueDate mustBe LocalDate.of(2023, 1, 1)
      }

      "must handle Left response with UpstreamErrorResponse" in {
        val mockHttpClient = mock[HttpClientV2]
        val mockConfig = mock[ServicesConfig]
        val mockRequestBuilder = mock[RequestBuilder]

        val upstreamError = uk.gov.hmrc.http.UpstreamErrorResponse("Bad Request", 400)

        when(mockConfig.baseUrl("cis-paye-penalties-and-appeals")).thenReturn(testBackendUrl)
        when(mockHttpClient.post(any())(any())).thenReturn(mockRequestBuilder)
        when(mockRequestBuilder.withBody(any())(any(), any(), any())).thenReturn(mockRequestBuilder)
        when(mockRequestBuilder.execute[Either[uk.gov.hmrc.http.UpstreamErrorResponse, GetAppealablePenaltyResponse]](any(), any()))
          .thenReturn(Future.successful(Left(upstreamError)))

        val connector = new CisPayePasConnector(mockHttpClient, mockConfig)

        whenReady(connector.getCisAppealablePenalty(testRequest).failed) { exception =>
          exception mustBe upstreamError
        }
      }

      "must handle general exceptions" in {
        val mockHttpClient = mock[HttpClientV2]
        val mockConfig = mock[ServicesConfig]
        val mockRequestBuilder = mock[RequestBuilder]
        val runtimeException = new RuntimeException("Connection failed")

        when(mockConfig.baseUrl("cis-paye-penalties-and-appeals")).thenReturn(testBackendUrl)
        when(mockHttpClient.post(any())(any())).thenReturn(mockRequestBuilder)
        when(mockRequestBuilder.withBody(any())(any(), any(), any())).thenReturn(mockRequestBuilder)
        when(mockRequestBuilder.execute[Either[uk.gov.hmrc.http.UpstreamErrorResponse, GetAppealablePenaltyResponse]](any(), any()))
          .thenReturn(Future.failed(runtimeException))

        val connector = new CisPayePasConnector(mockHttpClient, mockConfig)

        whenReady(connector.getCisAppealablePenalty(testRequest).failed) { exception =>
          exception mustBe a[RuntimeException]
          exception.getMessage mustBe "Connection failed"
        }
      }

      "must pass implicit HeaderCarrier to http client" in {
        val mockHttpClient = mock[HttpClientV2]
        val mockConfig = mock[ServicesConfig]
        val mockRequestBuilder = mock[RequestBuilder]
        val customHc = HeaderCarrier(sessionId = Some(uk.gov.hmrc.http.SessionId("test-session")))
        val expectedResult = GetAppealablePenaltyResponse(
          issueDate = LocalDate.of(2023, 1, 1),
          taxPeriodEndDate = LocalDate.of(2023, 4, 1),
          penaltyType = "CIS003",
          penaltyAmount = BigDecimal("999.23")
        )

        when(mockConfig.baseUrl("cis-paye-penalties-and-appeals")).thenReturn(testBackendUrl)
        when(mockHttpClient.post(any())(any())).thenReturn(mockRequestBuilder)
        when(mockRequestBuilder.withBody(any())(any(), any(), any())).thenReturn(mockRequestBuilder)
        when(mockRequestBuilder.execute[Either[uk.gov.hmrc.http.UpstreamErrorResponse, GetAppealablePenaltyResponse]](any(), any()))
          .thenReturn(Future.successful(Right(expectedResult)))

        val connector = new CisPayePasConnector(mockHttpClient, mockConfig)
        connector.getCisAppealablePenalty(testRequest)(customHc).futureValue

        verify(mockHttpClient, times(1)).post(any())(any())
      }
    }

    "getCisTaxpayer" - {

      val testRequest = GetTaxpayerRequest(
        hmrcOfficeNumber = "123",
        schemeReferenceNumber = "AB456"
      )

      val expectedResult = GetCisTaxpayerResponse(
        uniqueId = "1000123",
        taxOfficeNumber = "123",
        taxOfficeRef = "AB456",
        aoDistrict = Some("123"),
        aoPayType = Some("P"),
        aoCheckCode = Some("X"),
        aoReference = Some("00123456"),
        validBusinessAddr = None,
        correlation = None,
        ggAgentId = None,
        employerName1 = Some("ABC"),
        employerName2 = None,
        agentOwnRef = None,
        schemeName = Some("ABC Builders Ltd"),
        utr = Some("1234567890"),
        enrolledSig = None
      )

      "must return GetCisTaxpayerResponse when request is successful" in {
        val mockHttpClient = mock[HttpClientV2]
        val mockConfig = mock[ServicesConfig]
        val mockRequestBuilder = mock[RequestBuilder]

        when(mockConfig.baseUrl("cis-paye-penalties-and-appeals")).thenReturn(testBackendUrl)
        when(mockHttpClient.post(any())(any())).thenReturn(mockRequestBuilder)
        when(mockRequestBuilder.withBody(any())(any(), any(), any())).thenReturn(mockRequestBuilder)
        when(mockRequestBuilder.execute[Either[uk.gov.hmrc.http.UpstreamErrorResponse, GetCisTaxpayerResponse]](any(), any()))
          .thenReturn(Future.successful(Right(expectedResult)))

        val connector = new CisPayePasConnector(mockHttpClient, mockConfig)
        val result = connector.getCisTaxpayer(testRequest).futureValue

        result mustBe expectedResult
        result.schemeName mustBe Some("ABC Builders Ltd")
      }

      "must handle Left response with UpstreamErrorResponse" in {
        val mockHttpClient = mock[HttpClientV2]
        val mockConfig = mock[ServicesConfig]
        val mockRequestBuilder = mock[RequestBuilder]

        val upstreamError = uk.gov.hmrc.http.UpstreamErrorResponse("CIS taxpayer not found", 404)

        when(mockConfig.baseUrl("cis-paye-penalties-and-appeals")).thenReturn(testBackendUrl)
        when(mockHttpClient.post(any())(any())).thenReturn(mockRequestBuilder)
        when(mockRequestBuilder.withBody(any())(any(), any(), any())).thenReturn(mockRequestBuilder)
        when(mockRequestBuilder.execute[Either[uk.gov.hmrc.http.UpstreamErrorResponse, GetCisTaxpayerResponse]](any(), any()))
          .thenReturn(Future.successful(Left(upstreamError)))

        val connector = new CisPayePasConnector(mockHttpClient, mockConfig)

        whenReady(connector.getCisTaxpayer(testRequest).failed) { exception =>
          exception mustBe upstreamError
        }
      }

      "must handle general exceptions" in {
        val mockHttpClient = mock[HttpClientV2]
        val mockConfig = mock[ServicesConfig]
        val mockRequestBuilder = mock[RequestBuilder]
        val runtimeException = new RuntimeException("Connection failed")

        when(mockConfig.baseUrl("cis-paye-penalties-and-appeals")).thenReturn(testBackendUrl)
        when(mockHttpClient.post(any())(any())).thenReturn(mockRequestBuilder)
        when(mockRequestBuilder.withBody(any())(any(), any(), any())).thenReturn(mockRequestBuilder)
        when(mockRequestBuilder.execute[Either[uk.gov.hmrc.http.UpstreamErrorResponse, GetCisTaxpayerResponse]](any(), any()))
          .thenReturn(Future.failed(runtimeException))

        val connector = new CisPayePasConnector(mockHttpClient, mockConfig)

        whenReady(connector.getCisTaxpayer(testRequest).failed) { exception =>
          exception mustBe a[RuntimeException]
          exception.getMessage mustBe "Connection failed"
        }
      }

      "must pass implicit HeaderCarrier to http client" in {
        val mockHttpClient = mock[HttpClientV2]
        val mockConfig = mock[ServicesConfig]
        val mockRequestBuilder = mock[RequestBuilder]
        val customHc = HeaderCarrier(sessionId = Some(uk.gov.hmrc.http.SessionId("test-session")))

        when(mockConfig.baseUrl("cis-paye-penalties-and-appeals")).thenReturn(testBackendUrl)
        when(mockHttpClient.post(any())(any())).thenReturn(mockRequestBuilder)
        when(mockRequestBuilder.withBody(any())(any(), any(), any())).thenReturn(mockRequestBuilder)
        when(mockRequestBuilder.execute[Either[uk.gov.hmrc.http.UpstreamErrorResponse, GetCisTaxpayerResponse]](any(), any()))
          .thenReturn(Future.successful(Right(expectedResult)))

        val connector = new CisPayePasConnector(mockHttpClient, mockConfig)
        connector.getCisTaxpayer(testRequest)(customHc).futureValue

        verify(mockHttpClient, times(1)).post(any())(any())
      }
    }

    "getCisPenaltyAllowed" - {

      val testRequest = GetPenaltyAllowedRequest(
        hmrcOfficeNumber = 1L,
        schemeReferenceNumber = "HDZ",
        penaltyId = 1L
      )

      val expectedResponse = GetPenaltyAllowedResponse(
        allowed = true
      )

      "must return GetPenaltyAllowedResponse when request is successful" in {
        val mockHttpClient = mock[HttpClientV2]
        val mockConfig = mock[ServicesConfig]
        val mockRequestBuilder = mock[RequestBuilder]

        when(mockConfig.baseUrl("cis-paye-penalties-and-appeals")).thenReturn(testBackendUrl)
        when(mockHttpClient.post(any())(any())).thenReturn(mockRequestBuilder)
        when(mockRequestBuilder.withBody(any())(any(), any(), any())).thenReturn(mockRequestBuilder)
        when(mockRequestBuilder.execute[Either[uk.gov.hmrc.http.UpstreamErrorResponse, GetPenaltyAllowedResponse]](any(), any()))
          .thenReturn(Future.successful(Right(expectedResponse)))

        val connector = new CisPayePasConnector(mockHttpClient, mockConfig)
        val result = connector.getCisPenaltyAllowed(testRequest).futureValue

        result mustBe expectedResponse
        result mustBe a[GetPenaltyAllowedResponse]
      }

      "must handle Left response with UpstreamErrorResponse" in {
        val mockHttpClient = mock[HttpClientV2]
        val mockConfig = mock[ServicesConfig]
        val mockRequestBuilder = mock[RequestBuilder]

        val upstreamError = uk.gov.hmrc.http.UpstreamErrorResponse("Bad Request", 400)

        when(mockConfig.baseUrl("cis-paye-penalties-and-appeals")).thenReturn(testBackendUrl)
        when(mockHttpClient.post(any())(any())).thenReturn(mockRequestBuilder)
        when(mockRequestBuilder.withBody(any())(any(), any(), any())).thenReturn(mockRequestBuilder)
        when(mockRequestBuilder.execute[Either[uk.gov.hmrc.http.UpstreamErrorResponse, GetPenaltyAllowedResponse]](any(), any()))
          .thenReturn(Future.successful(Left(upstreamError)))

        val connector = new CisPayePasConnector(mockHttpClient, mockConfig)

        whenReady(connector.getCisPenaltyAllowed(testRequest).failed) { exception =>
          exception mustBe upstreamError
        }
      }

      "must handle general exceptions" in {
        val mockHttpClient = mock[HttpClientV2]
        val mockConfig = mock[ServicesConfig]
        val mockRequestBuilder = mock[RequestBuilder]
        val runtimeException = new RuntimeException("Connection failed")

        when(mockConfig.baseUrl("cis-paye-penalties-and-appeals")).thenReturn(testBackendUrl)
        when(mockHttpClient.post(any())(any())).thenReturn(mockRequestBuilder)
        when(mockRequestBuilder.withBody(any())(any(), any(), any())).thenReturn(mockRequestBuilder)
        when(mockRequestBuilder.execute[Either[uk.gov.hmrc.http.UpstreamErrorResponse, GetPenaltyAllowedResponse]](any(), any()))
          .thenReturn(Future.failed(runtimeException))

        val connector = new CisPayePasConnector(mockHttpClient, mockConfig)

        whenReady(connector.getCisPenaltyAllowed(testRequest).failed) { exception =>
          exception mustBe a[RuntimeException]
          exception.getMessage mustBe "Connection failed"
        }
      }

      "must pass implicit HeaderCarrier to http client" in {
        val mockHttpClient = mock[HttpClientV2]
        val mockConfig = mock[ServicesConfig]
        val mockRequestBuilder = mock[RequestBuilder]
        val customHc = HeaderCarrier(sessionId = Some(uk.gov.hmrc.http.SessionId("test-session")))

        when(mockConfig.baseUrl("cis-paye-penalties-and-appeals")).thenReturn(testBackendUrl)
        when(mockHttpClient.post(any())(any())).thenReturn(mockRequestBuilder)
        when(mockRequestBuilder.withBody(any())(any(), any(), any())).thenReturn(mockRequestBuilder)
        when(mockRequestBuilder.execute[Either[uk.gov.hmrc.http.UpstreamErrorResponse, GetPenaltyAllowedResponse]](any(), any()))
          .thenReturn(Future.successful(Right(expectedResponse)))

        val connector = new CisPayePasConnector(mockHttpClient, mockConfig)
        connector.getCisPenaltyAllowed(testRequest)(customHc).futureValue

        verify(mockHttpClient, times(1)).post(any())(any())
      }
    }

    "hasCisClient" - {

      val testRequest = HasCisClientRequest(
        agentDetails = AgentDetails(
          credentialId = "CRED01",
          irAgentId = "123456"
        ),
        contractorDetails = ContractorDetails(
          hmrcOfficeNumber = "754",
          schemeReferenceNumber = "EZ00100"
        )
      )

      val expectedResponse = HasClientResponse(
        hasClient = true
      )

      "must return HasClientResponse with hasClient true when request is successful" in {
        val mockHttpClient = mock[HttpClientV2]
        val mockConfig = mock[ServicesConfig]
        val mockRequestBuilder = mock[RequestBuilder]

        when(mockConfig.baseUrl("cis-paye-penalties-and-appeals")).thenReturn(testBackendUrl)
        when(mockHttpClient.post(any())(any())).thenReturn(mockRequestBuilder)
        when(mockRequestBuilder.withBody(any())(any(), any(), any())).thenReturn(mockRequestBuilder)
        when(mockRequestBuilder.execute[Either[uk.gov.hmrc.http.UpstreamErrorResponse, HasClientResponse]](any(), any()))
          .thenReturn(Future.successful(Right(expectedResponse)))

        val connector = new CisPayePasConnector(mockHttpClient, mockConfig)
        val result = connector.hasCisClient(testRequest).futureValue

        result mustBe expectedResponse
        result mustBe a[HasClientResponse]
      }

      "must return HasClientResponse with hasClient false when request is successful" in {
        val mockHttpClient = mock[HttpClientV2]
        val mockConfig = mock[ServicesConfig]
        val mockRequestBuilder = mock[RequestBuilder]

        when(mockConfig.baseUrl("cis-paye-penalties-and-appeals")).thenReturn(testBackendUrl)
        when(mockHttpClient.post(any())(any())).thenReturn(mockRequestBuilder)
        when(mockRequestBuilder.withBody(any())(any(), any(), any())).thenReturn(mockRequestBuilder)
        when(mockRequestBuilder.execute[Either[uk.gov.hmrc.http.UpstreamErrorResponse, HasClientResponse]](any(), any()))
          .thenReturn(Future.successful(Right(HasClientResponse(hasClient = false))))

        val connector = new CisPayePasConnector(mockHttpClient, mockConfig)
        val result = connector.hasCisClient(testRequest).futureValue

        result mustBe HasClientResponse(hasClient = false)
      }

      "must handle Left response with UpstreamErrorResponse" in {
        val mockHttpClient = mock[HttpClientV2]
        val mockConfig = mock[ServicesConfig]
        val mockRequestBuilder = mock[RequestBuilder]

        val upstreamError = uk.gov.hmrc.http.UpstreamErrorResponse("Bad Request", 400)

        when(mockConfig.baseUrl("cis-paye-penalties-and-appeals")).thenReturn(testBackendUrl)
        when(mockHttpClient.post(any())(any())).thenReturn(mockRequestBuilder)
        when(mockRequestBuilder.withBody(any())(any(), any(), any())).thenReturn(mockRequestBuilder)
        when(mockRequestBuilder.execute[Either[uk.gov.hmrc.http.UpstreamErrorResponse, HasClientResponse]](any(), any()))
          .thenReturn(Future.successful(Left(upstreamError)))

        val connector = new CisPayePasConnector(mockHttpClient, mockConfig)

        whenReady(connector.hasCisClient(testRequest).failed) { exception =>
          exception mustBe upstreamError
        }
      }

      "must handle general exceptions" in {
        val mockHttpClient = mock[HttpClientV2]
        val mockConfig = mock[ServicesConfig]
        val mockRequestBuilder = mock[RequestBuilder]
        val runtimeException = new RuntimeException("Connection failed")

        when(mockConfig.baseUrl("cis-paye-penalties-and-appeals")).thenReturn(testBackendUrl)
        when(mockHttpClient.post(any())(any())).thenReturn(mockRequestBuilder)
        when(mockRequestBuilder.withBody(any())(any(), any(), any())).thenReturn(mockRequestBuilder)
        when(mockRequestBuilder.execute[Either[uk.gov.hmrc.http.UpstreamErrorResponse, HasClientResponse]](any(), any()))
          .thenReturn(Future.failed(runtimeException))

        val connector = new CisPayePasConnector(mockHttpClient, mockConfig)

        whenReady(connector.hasCisClient(testRequest).failed) { exception =>
          exception mustBe a[RuntimeException]
          exception.getMessage mustBe "Connection failed"
        }
      }

      "must pass implicit HeaderCarrier to http client" in {
        val mockHttpClient = mock[HttpClientV2]
        val mockConfig = mock[ServicesConfig]
        val mockRequestBuilder = mock[RequestBuilder]
        val customHc = HeaderCarrier(sessionId = Some(uk.gov.hmrc.http.SessionId("test-session")))

        when(mockConfig.baseUrl("cis-paye-penalties-and-appeals")).thenReturn(testBackendUrl)
        when(mockHttpClient.post(any())(any())).thenReturn(mockRequestBuilder)
        when(mockRequestBuilder.withBody(any())(any(), any(), any())).thenReturn(mockRequestBuilder)
        when(mockRequestBuilder.execute[Either[uk.gov.hmrc.http.UpstreamErrorResponse, HasClientResponse]](any(), any()))
          .thenReturn(Future.successful(Right(expectedResponse)))

        val connector = new CisPayePasConnector(mockHttpClient, mockConfig)
        connector.hasCisClient(testRequest)(customHc).futureValue

        verify(mockHttpClient, times(1)).post(any())(any())
      }
    }

    // PAYE
    "createPayeAppeal" - {

      "must return CreateAppealResponse when request is successful" in {
        val mockHttpClient = mock[HttpClientV2]
        val mockConfig = mock[ServicesConfig]
        val mockRequestBuilder = mock[RequestBuilder]
        val testRequest = CreateAppealRequest(penaltyId = 1)
        val expectedResult = CreateAppealResponse(true)

        when(mockConfig.baseUrl("cis-paye-penalties-and-appeals")).thenReturn(testBackendUrl)
        when(mockHttpClient.post(any())(any())).thenReturn(mockRequestBuilder)
        when(mockRequestBuilder.withBody(any())(any(), any(), any())).thenReturn(mockRequestBuilder)
        when(mockRequestBuilder.execute[Either[uk.gov.hmrc.http.UpstreamErrorResponse, CreateAppealResponse]](any(), any()))
          .thenReturn(Future.successful(Right(expectedResult)))

        val connector = new CisPayePasConnector(mockHttpClient, mockConfig)
        val result = connector.createPayeAppeal(testRequest).futureValue

        result mustBe expectedResult
        result.created mustBe true
      }

      "must handle Left response with UpstreamErrorResponse" in {
        val mockHttpClient = mock[HttpClientV2]
        val mockConfig = mock[ServicesConfig]
        val mockRequestBuilder = mock[RequestBuilder]
        val testRequest = CreateAppealRequest(penaltyId = 1)

        val upstreamError = uk.gov.hmrc.http.UpstreamErrorResponse("Bad Request", 400)

        when(mockConfig.baseUrl("cis-paye-penalties-and-appeals")).thenReturn(testBackendUrl)
        when(mockHttpClient.post(any())(any())).thenReturn(mockRequestBuilder)
        when(mockRequestBuilder.withBody(any())(any(), any(), any())).thenReturn(mockRequestBuilder)
        when(mockRequestBuilder.execute[Either[uk.gov.hmrc.http.UpstreamErrorResponse, CreateAppealResponse]](any(), any()))
          .thenReturn(Future.successful(Left(upstreamError)))

        val connector = new CisPayePasConnector(mockHttpClient, mockConfig)

        whenReady(connector.createPayeAppeal(testRequest).failed) { exception =>
          exception mustBe upstreamError
        }
      }

      "must handle general exceptions" in {
        val mockHttpClient = mock[HttpClientV2]
        val mockConfig = mock[ServicesConfig]
        val mockRequestBuilder = mock[RequestBuilder]
        val testRequest = CreateAppealRequest(penaltyId = 1)
        val runtimeException = new RuntimeException("Connection failed")

        when(mockConfig.baseUrl("cis-paye-penalties-and-appeals")).thenReturn(testBackendUrl)
        when(mockHttpClient.post(any())(any())).thenReturn(mockRequestBuilder)
        when(mockRequestBuilder.withBody(any())(any(), any(), any())).thenReturn(mockRequestBuilder)
        when(mockRequestBuilder.execute[Either[uk.gov.hmrc.http.UpstreamErrorResponse, CreateAppealResponse]](any(), any()))
          .thenReturn(Future.failed(runtimeException))

        val connector = new CisPayePasConnector(mockHttpClient, mockConfig)

        whenReady(connector.createPayeAppeal(testRequest).failed) { exception =>
          exception mustBe a[RuntimeException]
          exception.getMessage mustBe "Connection failed"
        }
      }

      "must pass implicit HeaderCarrier to http client" in {
        val mockHttpClient = mock[HttpClientV2]
        val mockConfig = mock[ServicesConfig]
        val mockRequestBuilder = mock[RequestBuilder]
        val customHc = HeaderCarrier(sessionId = Some(uk.gov.hmrc.http.SessionId("test-session")))
        val testRequest = CreateAppealRequest(penaltyId = 1)
        val expectedResult = CreateAppealResponse(created = true)

        when(mockConfig.baseUrl("cis-paye-penalties-and-appeals")).thenReturn(testBackendUrl)
        when(mockHttpClient.post(any())(any())).thenReturn(mockRequestBuilder)
        when(mockRequestBuilder.withBody(any())(any(), any(), any())).thenReturn(mockRequestBuilder)
        when(mockRequestBuilder.execute[Either[uk.gov.hmrc.http.UpstreamErrorResponse, CreateAppealResponse]](any(), any()))
          .thenReturn(Future.successful(Right(expectedResult)))

        val connector = new CisPayePasConnector(mockHttpClient, mockConfig)
        connector.createPayeAppeal(testRequest)(customHc).futureValue

        verify(mockHttpClient, times(1)).post(any())(any())
      }
    }

    "getPayeAppealablePenalties" - {

      val testRequest = GetAppealablePenaltiesRequest(
        hmrcOfficeNumber = "123",
        schemeReferenceNumber = "AB456",
        startRow = 1L,
        endRow = 10L
      )

      val expectedResponse = GetAppealablePenaltiesResponse(
        total = 2,
        appealablePenalties = List(
          GetAppealablePenaltyItem(
            penaltyId = 10001,
            issueDate = LocalDate.of(2023, 1, 1),
            taxPeriodEndDate = LocalDate.of(2023, 4, 1),
            penaltyType = "PAYE3",
            penaltyAmount = BigDecimal(999.23)
          ),
          GetAppealablePenaltyItem(
            penaltyId = 10002,
            issueDate = LocalDate.of(2023, 1, 1),
            taxPeriodEndDate = LocalDate.of(2023, 4, 1),
            penaltyType = "PAYE3",
            penaltyAmount = BigDecimal(999.23)
          )
        )
      )

      "must return GetAppealablePenaltiesResponse when request is successful" in {
        val mockHttpClient = mock[HttpClientV2]
        val mockConfig = mock[ServicesConfig]
        val mockRequestBuilder = mock[RequestBuilder]

        when(mockConfig.baseUrl("cis-paye-penalties-and-appeals")).thenReturn(testBackendUrl)
        when(mockHttpClient.post(any())(any())).thenReturn(mockRequestBuilder)
        when(mockRequestBuilder.withBody(any())(any(), any(), any())).thenReturn(mockRequestBuilder)
        when(mockRequestBuilder.execute[Either[uk.gov.hmrc.http.UpstreamErrorResponse, GetAppealablePenaltiesResponse]](any(), any()))
          .thenReturn(Future.successful(Right(expectedResponse)))

        val connector = new CisPayePasConnector(mockHttpClient, mockConfig)
        val result = connector.getPayeAppealablePenalties(testRequest).futureValue

        result mustBe expectedResponse
        result mustBe a[GetAppealablePenaltiesResponse]
      }

      "must handle Left response with UpstreamErrorResponse" in {
        val mockHttpClient = mock[HttpClientV2]
        val mockConfig = mock[ServicesConfig]
        val mockRequestBuilder = mock[RequestBuilder]

        val upstreamError = uk.gov.hmrc.http.UpstreamErrorResponse("Bad Request", 400)

        when(mockConfig.baseUrl("cis-paye-penalties-and-appeals")).thenReturn(testBackendUrl)
        when(mockHttpClient.post(any())(any())).thenReturn(mockRequestBuilder)
        when(mockRequestBuilder.withBody(any())(any(), any(), any())).thenReturn(mockRequestBuilder)
        when(mockRequestBuilder.execute[Either[uk.gov.hmrc.http.UpstreamErrorResponse, GetAppealablePenaltiesResponse]](any(), any()))
          .thenReturn(Future.successful(Left(upstreamError)))

        val connector = new CisPayePasConnector(mockHttpClient, mockConfig)

        whenReady(connector.getPayeAppealablePenalties(testRequest).failed) { exception =>
          exception mustBe upstreamError
        }
      }

      "must handle general exceptions" in {
        val mockHttpClient = mock[HttpClientV2]
        val mockConfig = mock[ServicesConfig]
        val mockRequestBuilder = mock[RequestBuilder]
        val runtimeException = new RuntimeException("Connection failed")

        when(mockConfig.baseUrl("cis-paye-penalties-and-appeals")).thenReturn(testBackendUrl)
        when(mockHttpClient.post(any())(any())).thenReturn(mockRequestBuilder)
        when(mockRequestBuilder.withBody(any())(any(), any(), any())).thenReturn(mockRequestBuilder)
        when(mockRequestBuilder.execute[Either[uk.gov.hmrc.http.UpstreamErrorResponse, GetAppealablePenaltiesResponse]](any(), any()))
          .thenReturn(Future.failed(runtimeException))

        val connector = new CisPayePasConnector(mockHttpClient, mockConfig)

        whenReady(connector.getPayeAppealablePenalties(testRequest).failed) { exception =>
          exception mustBe a[RuntimeException]
          exception.getMessage mustBe "Connection failed"
        }
      }

      "must pass implicit HeaderCarrier to http client" in {
        val mockHttpClient = mock[HttpClientV2]
        val mockConfig = mock[ServicesConfig]
        val mockRequestBuilder = mock[RequestBuilder]
        val customHc = HeaderCarrier(sessionId = Some(uk.gov.hmrc.http.SessionId("test-session")))

        when(mockConfig.baseUrl("cis-paye-penalties-and-appeals")).thenReturn(testBackendUrl)
        when(mockHttpClient.post(any())(any())).thenReturn(mockRequestBuilder)
        when(mockRequestBuilder.withBody(any())(any(), any(), any())).thenReturn(mockRequestBuilder)
        when(mockRequestBuilder.execute[Either[uk.gov.hmrc.http.UpstreamErrorResponse, GetAppealablePenaltiesResponse]](any(), any()))
          .thenReturn(Future.successful(Right(expectedResponse)))

        val connector = new CisPayePasConnector(mockHttpClient, mockConfig)
        connector.getPayeAppealablePenalties(testRequest)(customHc).futureValue

        verify(mockHttpClient, times(1)).post(any())(any())
      }
    }

    "getPayeAppealablePenalty" - {

      val testRequest = GetAppealablePenaltyRequest(
        penaltyId = 1L,
        hmrcOfficeNumber = "840123",
        schemeReferenceNumber = "098345"
      )

      "must return GetPayeAppealablePenaltyResponse when request is successful" in {
        val mockHttpClient = mock[HttpClientV2]
        val mockConfig = mock[ServicesConfig]
        val mockRequestBuilder = mock[RequestBuilder]
        val expectedResult = GetAppealablePenaltyResponse(
          issueDate = LocalDate.of(2023, 1, 1),
          taxPeriodEndDate = LocalDate.of(2023, 4, 1),
          penaltyType = "PAYE3",
          penaltyAmount = BigDecimal("999.23")
        )

        when(mockConfig.baseUrl("cis-paye-penalties-and-appeals")).thenReturn(testBackendUrl)
        when(mockHttpClient.post(any())(any())).thenReturn(mockRequestBuilder)
        when(mockRequestBuilder.withBody(any())(any(), any(), any())).thenReturn(mockRequestBuilder)
        when(mockRequestBuilder.execute[Either[uk.gov.hmrc.http.UpstreamErrorResponse, GetAppealablePenaltyResponse]](any(), any()))
          .thenReturn(Future.successful(Right(expectedResult)))

        val connector = new CisPayePasConnector(mockHttpClient, mockConfig)
        val result = connector.getPayeAppealablePenalty(testRequest).futureValue

        result mustBe expectedResult
        result.issueDate mustBe LocalDate.of(2023, 1, 1)
      }

      "must handle Left response with UpstreamErrorResponse" in {
        val mockHttpClient = mock[HttpClientV2]
        val mockConfig = mock[ServicesConfig]
        val mockRequestBuilder = mock[RequestBuilder]

        val upstreamError = uk.gov.hmrc.http.UpstreamErrorResponse("Bad Request", 400)

        when(mockConfig.baseUrl("cis-paye-penalties-and-appeals")).thenReturn(testBackendUrl)
        when(mockHttpClient.post(any())(any())).thenReturn(mockRequestBuilder)
        when(mockRequestBuilder.withBody(any())(any(), any(), any())).thenReturn(mockRequestBuilder)
        when(mockRequestBuilder.execute[Either[uk.gov.hmrc.http.UpstreamErrorResponse, GetAppealablePenaltyResponse]](any(), any()))
          .thenReturn(Future.successful(Left(upstreamError)))

        val connector = new CisPayePasConnector(mockHttpClient, mockConfig)

        whenReady(connector.getPayeAppealablePenalty(testRequest).failed) { exception =>
          exception mustBe upstreamError
        }
      }

      "must handle general exceptions" in {
        val mockHttpClient = mock[HttpClientV2]
        val mockConfig = mock[ServicesConfig]
        val mockRequestBuilder = mock[RequestBuilder]
        val runtimeException = new RuntimeException("Connection failed")

        when(mockConfig.baseUrl("cis-paye-penalties-and-appeals")).thenReturn(testBackendUrl)
        when(mockHttpClient.post(any())(any())).thenReturn(mockRequestBuilder)
        when(mockRequestBuilder.withBody(any())(any(), any(), any())).thenReturn(mockRequestBuilder)
        when(mockRequestBuilder.execute[Either[uk.gov.hmrc.http.UpstreamErrorResponse, GetAppealablePenaltyResponse]](any(), any()))
          .thenReturn(Future.failed(runtimeException))

        val connector = new CisPayePasConnector(mockHttpClient, mockConfig)

        whenReady(connector.getPayeAppealablePenalty(testRequest).failed) { exception =>
          exception mustBe a[RuntimeException]
          exception.getMessage mustBe "Connection failed"
        }
      }

      "must pass implicit HeaderCarrier to http client" in {
        val mockHttpClient = mock[HttpClientV2]
        val mockConfig = mock[ServicesConfig]
        val mockRequestBuilder = mock[RequestBuilder]
        val customHc = HeaderCarrier(sessionId = Some(uk.gov.hmrc.http.SessionId("test-session")))
        val expectedResult = GetAppealablePenaltyResponse(
          issueDate = LocalDate.of(2023, 1, 1),
          taxPeriodEndDate = LocalDate.of(2023, 4, 1),
          penaltyType = "PAYE3",
          penaltyAmount = BigDecimal("999.23")
        )

        when(mockConfig.baseUrl("cis-paye-penalties-and-appeals")).thenReturn(testBackendUrl)
        when(mockHttpClient.post(any())(any())).thenReturn(mockRequestBuilder)
        when(mockRequestBuilder.withBody(any())(any(), any(), any())).thenReturn(mockRequestBuilder)
        when(mockRequestBuilder.execute[Either[uk.gov.hmrc.http.UpstreamErrorResponse, GetAppealablePenaltyResponse]](any(), any()))
          .thenReturn(Future.successful(Right(expectedResult)))

        val connector = new CisPayePasConnector(mockHttpClient, mockConfig)
        connector.getPayeAppealablePenalty(testRequest)(customHc).futureValue

        verify(mockHttpClient, times(1)).post(any())(any())
      }
    }

    "getPayeTaxpayer" - {

      val testRequest = GetTaxpayerRequest(
        hmrcOfficeNumber = "123",
        schemeReferenceNumber = "AB456"
      )

      val expectedResult = GetPayeTaxpayerResponse(
        penaltyId = 1000123L,
        instanceId = 2000123L,
        hmrcOfficeNumber = "123",
        schemeReferenceNumber = "AB456",
        employerName1 = Some("ABC"),
        employerName2 = None,
        agentOwnRef = None
      )

      "must return GetPayeTaxpayerResponse when request is successful" in {
        val mockHttpClient = mock[HttpClientV2]
        val mockConfig = mock[ServicesConfig]
        val mockRequestBuilder = mock[RequestBuilder]

        when(mockConfig.baseUrl("cis-paye-penalties-and-appeals")).thenReturn(testBackendUrl)
        when(mockHttpClient.post(any())(any())).thenReturn(mockRequestBuilder)
        when(mockRequestBuilder.withBody(any())(any(), any(), any())).thenReturn(mockRequestBuilder)
        when(mockRequestBuilder.execute[Either[uk.gov.hmrc.http.UpstreamErrorResponse, GetPayeTaxpayerResponse]](any(), any()))
          .thenReturn(Future.successful(Right(expectedResult)))

        val connector = new CisPayePasConnector(mockHttpClient, mockConfig)
        val result = connector.getPayeTaxpayer(testRequest).futureValue

        result mustBe expectedResult
        result.employerName1 mustBe Some("ABC")
      }

      "must handle Left response with UpstreamErrorResponse" in {
        val mockHttpClient = mock[HttpClientV2]
        val mockConfig = mock[ServicesConfig]
        val mockRequestBuilder = mock[RequestBuilder]

        val upstreamError = uk.gov.hmrc.http.UpstreamErrorResponse("PAYE taxpayer not found", 404)

        when(mockConfig.baseUrl("cis-paye-penalties-and-appeals")).thenReturn(testBackendUrl)
        when(mockHttpClient.post(any())(any())).thenReturn(mockRequestBuilder)
        when(mockRequestBuilder.withBody(any())(any(), any(), any())).thenReturn(mockRequestBuilder)
        when(mockRequestBuilder.execute[Either[uk.gov.hmrc.http.UpstreamErrorResponse, GetPayeTaxpayerResponse]](any(), any()))
          .thenReturn(Future.successful(Left(upstreamError)))

        val connector = new CisPayePasConnector(mockHttpClient, mockConfig)

        whenReady(connector.getPayeTaxpayer(testRequest).failed) { exception =>
          exception mustBe upstreamError
        }
      }

      "must handle general exceptions" in {
        val mockHttpClient = mock[HttpClientV2]
        val mockConfig = mock[ServicesConfig]
        val mockRequestBuilder = mock[RequestBuilder]
        val runtimeException = new RuntimeException("Connection failed")

        when(mockConfig.baseUrl("cis-paye-penalties-and-appeals")).thenReturn(testBackendUrl)
        when(mockHttpClient.post(any())(any())).thenReturn(mockRequestBuilder)
        when(mockRequestBuilder.withBody(any())(any(), any(), any())).thenReturn(mockRequestBuilder)
        when(mockRequestBuilder.execute[Either[uk.gov.hmrc.http.UpstreamErrorResponse, GetPayeTaxpayerResponse]](any(), any()))
          .thenReturn(Future.failed(runtimeException))

        val connector = new CisPayePasConnector(mockHttpClient, mockConfig)

        whenReady(connector.getPayeTaxpayer(testRequest).failed) { exception =>
          exception mustBe a[RuntimeException]
          exception.getMessage mustBe "Connection failed"
        }
      }

      "must pass implicit HeaderCarrier to http client" in {
        val mockHttpClient = mock[HttpClientV2]
        val mockConfig = mock[ServicesConfig]
        val mockRequestBuilder = mock[RequestBuilder]
        val customHc = HeaderCarrier(sessionId = Some(uk.gov.hmrc.http.SessionId("test-session")))

        when(mockConfig.baseUrl("cis-paye-penalties-and-appeals")).thenReturn(testBackendUrl)
        when(mockHttpClient.post(any())(any())).thenReturn(mockRequestBuilder)
        when(mockRequestBuilder.withBody(any())(any(), any(), any())).thenReturn(mockRequestBuilder)
        when(mockRequestBuilder.execute[Either[uk.gov.hmrc.http.UpstreamErrorResponse, GetPayeTaxpayerResponse]](any(), any()))
          .thenReturn(Future.successful(Right(expectedResult)))

        val connector = new CisPayePasConnector(mockHttpClient, mockConfig)
        connector.getPayeTaxpayer(testRequest)(customHc).futureValue

        verify(mockHttpClient, times(1)).post(any())(any())
      }
    }
  }
  "getPayePenaltyAllowed" - {

    val testRequest = GetPenaltyAllowedRequest(
      hmrcOfficeNumber = 1L,
      schemeReferenceNumber = "HDZ",
      penaltyId = 1L
    )

    val expectedResponse = GetPenaltyAllowedResponse(
      allowed = true
    )

    "must return GetPenaltyAllowedResponse when request is successful" in {
      val mockHttpClient = mock[HttpClientV2]
      val mockConfig = mock[ServicesConfig]
      val mockRequestBuilder = mock[RequestBuilder]

      when(mockConfig.baseUrl("cis-paye-penalties-and-appeals")).thenReturn(testBackendUrl)
      when(mockHttpClient.post(any())(any())).thenReturn(mockRequestBuilder)
      when(mockRequestBuilder.withBody(any())(any(), any(), any())).thenReturn(mockRequestBuilder)
      when(mockRequestBuilder.execute[Either[uk.gov.hmrc.http.UpstreamErrorResponse, GetPenaltyAllowedResponse]](any(), any()))
        .thenReturn(Future.successful(Right(expectedResponse)))

      val connector = new CisPayePasConnector(mockHttpClient, mockConfig)
      val result = connector.getPayePenaltyAllowed(testRequest).futureValue

      result mustBe expectedResponse
      result mustBe a[GetPenaltyAllowedResponse]
    }

    "must handle Left response with UpstreamErrorResponse" in {
      val mockHttpClient = mock[HttpClientV2]
      val mockConfig = mock[ServicesConfig]
      val mockRequestBuilder = mock[RequestBuilder]

      val upstreamError = uk.gov.hmrc.http.UpstreamErrorResponse("Bad Request", 400)

      when(mockConfig.baseUrl("cis-paye-penalties-and-appeals")).thenReturn(testBackendUrl)
      when(mockHttpClient.post(any())(any())).thenReturn(mockRequestBuilder)
      when(mockRequestBuilder.withBody(any())(any(), any(), any())).thenReturn(mockRequestBuilder)
      when(mockRequestBuilder.execute[Either[uk.gov.hmrc.http.UpstreamErrorResponse, GetPenaltyAllowedResponse]](any(), any()))
        .thenReturn(Future.successful(Left(upstreamError)))

      val connector = new CisPayePasConnector(mockHttpClient, mockConfig)

      whenReady(connector.getPayePenaltyAllowed(testRequest).failed) { exception =>
        exception mustBe upstreamError
      }
    }

    "must handle general exceptions" in {
      val mockHttpClient = mock[HttpClientV2]
      val mockConfig = mock[ServicesConfig]
      val mockRequestBuilder = mock[RequestBuilder]
      val runtimeException = new RuntimeException("Connection failed")

      when(mockConfig.baseUrl("cis-paye-penalties-and-appeals")).thenReturn(testBackendUrl)
      when(mockHttpClient.post(any())(any())).thenReturn(mockRequestBuilder)
      when(mockRequestBuilder.withBody(any())(any(), any(), any())).thenReturn(mockRequestBuilder)
      when(mockRequestBuilder.execute[Either[uk.gov.hmrc.http.UpstreamErrorResponse, GetPenaltyAllowedResponse]](any(), any()))
        .thenReturn(Future.failed(runtimeException))

      val connector = new CisPayePasConnector(mockHttpClient, mockConfig)

      whenReady(connector.getPayePenaltyAllowed(testRequest).failed) { exception =>
        exception mustBe a[RuntimeException]
        exception.getMessage mustBe "Connection failed"
      }
    }

    "must pass implicit HeaderCarrier to http client" in {
      val mockHttpClient = mock[HttpClientV2]
      val mockConfig = mock[ServicesConfig]
      val mockRequestBuilder = mock[RequestBuilder]
      val customHc = HeaderCarrier(sessionId = Some(uk.gov.hmrc.http.SessionId("test-session")))

      when(mockConfig.baseUrl("cis-paye-penalties-and-appeals")).thenReturn(testBackendUrl)
      when(mockHttpClient.post(any())(any())).thenReturn(mockRequestBuilder)
      when(mockRequestBuilder.withBody(any())(any(), any(), any())).thenReturn(mockRequestBuilder)
      when(mockRequestBuilder.execute[Either[uk.gov.hmrc.http.UpstreamErrorResponse, GetPenaltyAllowedResponse]](any(), any()))
        .thenReturn(Future.successful(Right(expectedResponse)))

      val connector = new CisPayePasConnector(mockHttpClient, mockConfig)
      connector.getPayePenaltyAllowed(testRequest)(customHc).futureValue

      verify(mockHttpClient, times(1)).post(any())(any())
    }
  }

  "getClientListDownloadStatus" - {

    val testRequest = ClientListStatusRequest(credentialId = "123", serviceId = "CIS")
    val expectedResponse = ClientListStatusResponse(status = "Succeeded")

    "must return ClientListStatusResponse when request is successful" in {
      val mockHttpClient = mock[HttpClientV2]
      val mockConfig = mock[ServicesConfig]
      val mockRequestBuilder = mock[RequestBuilder]

      when(mockConfig.baseUrl("cis-paye-penalties-and-appeals")).thenReturn(testBackendUrl)
      when(mockHttpClient.post(any())(any())).thenReturn(mockRequestBuilder)
      when(mockRequestBuilder.withBody(any())(any(), any(), any())).thenReturn(mockRequestBuilder)
      when(mockRequestBuilder.execute[Either[uk.gov.hmrc.http.UpstreamErrorResponse, ClientListStatusResponse]](any(), any()))
        .thenReturn(Future.successful(Right(expectedResponse)))

      val connector = new CisPayePasConnector(mockHttpClient, mockConfig)
      val result = connector.getClientListDownloadStatus(testRequest).futureValue

      result mustBe expectedResponse
      result mustBe a[ClientListStatusResponse]
    }

    "must handle Left response with UpstreamErrorResponse" in {
      val mockHttpClient = mock[HttpClientV2]
      val mockConfig = mock[ServicesConfig]
      val mockRequestBuilder = mock[RequestBuilder]

      val upstreamError = uk.gov.hmrc.http.UpstreamErrorResponse("Bad Request", 400)

      when(mockConfig.baseUrl("cis-paye-penalties-and-appeals")).thenReturn(testBackendUrl)
      when(mockHttpClient.post(any())(any())).thenReturn(mockRequestBuilder)
      when(mockRequestBuilder.withBody(any())(any(), any(), any())).thenReturn(mockRequestBuilder)
      when(mockRequestBuilder.execute[Either[uk.gov.hmrc.http.UpstreamErrorResponse, ClientListStatusResponse]](any(), any()))
        .thenReturn(Future.successful(Left(upstreamError)))

      val connector = new CisPayePasConnector(mockHttpClient, mockConfig)

      whenReady(connector.getClientListDownloadStatus(testRequest).failed) { exception =>
        exception mustBe upstreamError
      }
    }

    "must handle general exceptions" in {
      val mockHttpClient = mock[HttpClientV2]
      val mockConfig = mock[ServicesConfig]
      val mockRequestBuilder = mock[RequestBuilder]
      val runtimeException = new RuntimeException("Connection failed")

      when(mockConfig.baseUrl("cis-paye-penalties-and-appeals")).thenReturn(testBackendUrl)
      when(mockHttpClient.post(any())(any())).thenReturn(mockRequestBuilder)
      when(mockRequestBuilder.withBody(any())(any(), any(), any())).thenReturn(mockRequestBuilder)
      when(mockRequestBuilder.execute[Either[uk.gov.hmrc.http.UpstreamErrorResponse, ClientListStatusResponse]](any(), any()))
        .thenReturn(Future.failed(runtimeException))

      val connector = new CisPayePasConnector(mockHttpClient, mockConfig)

      whenReady(connector.getClientListDownloadStatus(testRequest).failed) { exception =>
        exception mustBe a[RuntimeException]
        exception.getMessage mustBe "Connection failed"
      }
    }

    "must pass implicit HeaderCarrier to http client" in {
      val mockHttpClient = mock[HttpClientV2]
      val mockConfig = mock[ServicesConfig]
      val mockRequestBuilder = mock[RequestBuilder]
      val customHc = HeaderCarrier(sessionId = Some(uk.gov.hmrc.http.SessionId("test-session")))

      when(mockConfig.baseUrl("cis-paye-penalties-and-appeals")).thenReturn(testBackendUrl)
      when(mockHttpClient.post(any())(any())).thenReturn(mockRequestBuilder)
      when(mockRequestBuilder.withBody(any())(any(), any(), any())).thenReturn(mockRequestBuilder)
      when(mockRequestBuilder.execute[Either[uk.gov.hmrc.http.UpstreamErrorResponse, ClientListStatusResponse]](any(), any()))
        .thenReturn(Future.successful(Right(expectedResponse)))

      val connector = new CisPayePasConnector(mockHttpClient, mockConfig)
      connector.getClientListDownloadStatus(testRequest)(customHc).futureValue

      verify(mockHttpClient, times(1)).post(any())(any())
    }
  }
  "initiateClientListDownload" - {

    val testRequest = InitiateClientListDownloadRequest(serviceId = "CIS", credentialId = "123", agentId = "A1")
    val expectedResponse = InitiateClientListDownloadResponse(browserInterval = 8000, businessServiceIntervals = Seq(1000, 2000))

    def setup(result: Future[Either[uk.gov.hmrc.http.UpstreamErrorResponse, InitiateClientListDownloadResponse]]): CisPayePasConnector = {
      val mockHttpClient = mock[HttpClientV2]
      val mockConfig = mock[ServicesConfig]
      val mockRequestBuilder = mock[RequestBuilder]

      when(mockConfig.baseUrl("cis-paye-penalties-and-appeals")).thenReturn(testBackendUrl)
      when(mockHttpClient.post(any())(any())).thenReturn(mockRequestBuilder)
      when(mockRequestBuilder.withBody(any())(any(), any(), any())).thenReturn(mockRequestBuilder)
      when(mockRequestBuilder.execute[Either[uk.gov.hmrc.http.UpstreamErrorResponse, InitiateClientListDownloadResponse]](any(), any()))
        .thenReturn(result)

      new CisPayePasConnector(mockHttpClient, mockConfig)
    }

    "must return InitiateClientListDownloadResponse when request is successful" in {
      val connector = setup(Future.successful(Right(expectedResponse)))

      connector.initiateClientListDownload(testRequest).futureValue mustBe expectedResponse
    }

    "must handle Left response with UpstreamErrorResponse" in {
      val upstreamError = uk.gov.hmrc.http.UpstreamErrorResponse("Bad Request", 400)
      val connector = setup(Future.successful(Left(upstreamError)))

      whenReady(connector.initiateClientListDownload(testRequest).failed) { exception =>
        exception mustBe upstreamError
      }
    }

    "must handle general exceptions" in {
      val connector = setup(Future.failed(new RuntimeException("Connection failed")))

      whenReady(connector.initiateClientListDownload(testRequest).failed) { exception =>
        exception mustBe a[RuntimeException]
        exception.getMessage mustBe "Connection failed"
      }
    }

    "hasPayeClient" - {

      val testRequest = HasPayeClientRequest(
        agentDetails = AgentDetails(
          credentialId = "CRED01",
          irAgentId = "123456"
        ),
        employerDetails = EmployerDetails(
          hmrcOfficeNumber = "840",
          schemeReferenceNumber = "MZ00064"
        )
      )

      val expectedResponse = HasClientResponse(
        hasClient = true
      )

      "must return HasClientResponse with hasClient true when request is successful" in {
        val mockHttpClient = mock[HttpClientV2]
        val mockConfig = mock[ServicesConfig]
        val mockRequestBuilder = mock[RequestBuilder]

        when(mockConfig.baseUrl("cis-paye-penalties-and-appeals")).thenReturn(testBackendUrl)
        when(mockHttpClient.post(any())(any())).thenReturn(mockRequestBuilder)
        when(mockRequestBuilder.withBody(any())(any(), any(), any())).thenReturn(mockRequestBuilder)
        when(mockRequestBuilder.execute[Either[uk.gov.hmrc.http.UpstreamErrorResponse, HasClientResponse]](any(), any()))
          .thenReturn(Future.successful(Right(expectedResponse)))

        val connector = new CisPayePasConnector(mockHttpClient, mockConfig)
        val result = connector.hasPayeClient(testRequest).futureValue

        result mustBe expectedResponse
        result mustBe a[HasClientResponse]
      }

      "must return HasClientResponse with hasClient false when request is successful" in {
        val mockHttpClient = mock[HttpClientV2]
        val mockConfig = mock[ServicesConfig]
        val mockRequestBuilder = mock[RequestBuilder]

        when(mockConfig.baseUrl("cis-paye-penalties-and-appeals")).thenReturn(testBackendUrl)
        when(mockHttpClient.post(any())(any())).thenReturn(mockRequestBuilder)
        when(mockRequestBuilder.withBody(any())(any(), any(), any())).thenReturn(mockRequestBuilder)
        when(mockRequestBuilder.execute[Either[uk.gov.hmrc.http.UpstreamErrorResponse, HasClientResponse]](any(), any()))
          .thenReturn(Future.successful(Right(HasClientResponse(hasClient = false))))

        val connector = new CisPayePasConnector(mockHttpClient, mockConfig)
        val result = connector.hasPayeClient(testRequest).futureValue

        result mustBe HasClientResponse(hasClient = false)
      }

      "must handle Left response with UpstreamErrorResponse" in {
        val mockHttpClient = mock[HttpClientV2]
        val mockConfig = mock[ServicesConfig]
        val mockRequestBuilder = mock[RequestBuilder]

        val upstreamError = uk.gov.hmrc.http.UpstreamErrorResponse("Bad Request", 400)

        when(mockConfig.baseUrl("cis-paye-penalties-and-appeals")).thenReturn(testBackendUrl)
        when(mockHttpClient.post(any())(any())).thenReturn(mockRequestBuilder)
        when(mockRequestBuilder.withBody(any())(any(), any(), any())).thenReturn(mockRequestBuilder)
        when(mockRequestBuilder.execute[Either[uk.gov.hmrc.http.UpstreamErrorResponse, HasClientResponse]](any(), any()))
          .thenReturn(Future.successful(Left(upstreamError)))

        val connector = new CisPayePasConnector(mockHttpClient, mockConfig)

        whenReady(connector.hasPayeClient(testRequest).failed) { exception =>
          exception mustBe upstreamError
        }
      }

      "must handle general exceptions" in {
        val mockHttpClient = mock[HttpClientV2]
        val mockConfig = mock[ServicesConfig]
        val mockRequestBuilder = mock[RequestBuilder]
        val runtimeException = new RuntimeException("Connection failed")

        when(mockConfig.baseUrl("cis-paye-penalties-and-appeals")).thenReturn(testBackendUrl)
        when(mockHttpClient.post(any())(any())).thenReturn(mockRequestBuilder)
        when(mockRequestBuilder.withBody(any())(any(), any(), any())).thenReturn(mockRequestBuilder)
        when(mockRequestBuilder.execute[Either[uk.gov.hmrc.http.UpstreamErrorResponse, HasClientResponse]](any(), any()))
          .thenReturn(Future.failed(runtimeException))

        val connector = new CisPayePasConnector(mockHttpClient, mockConfig)

        whenReady(connector.hasPayeClient(testRequest).failed) { exception =>
          exception mustBe a[RuntimeException]
          exception.getMessage mustBe "Connection failed"
        }
      }

      "must pass implicit HeaderCarrier to http client" in {
        val mockHttpClient = mock[HttpClientV2]
        val mockConfig = mock[ServicesConfig]
        val mockRequestBuilder = mock[RequestBuilder]
        val customHc = HeaderCarrier(sessionId = Some(uk.gov.hmrc.http.SessionId("test-session")))

        when(mockConfig.baseUrl("cis-paye-penalties-and-appeals")).thenReturn(testBackendUrl)
        when(mockHttpClient.post(any())(any())).thenReturn(mockRequestBuilder)
        when(mockRequestBuilder.withBody(any())(any(), any(), any())).thenReturn(mockRequestBuilder)
        when(mockRequestBuilder.execute[Either[uk.gov.hmrc.http.UpstreamErrorResponse, HasClientResponse]](any(), any()))
          .thenReturn(Future.successful(Right(expectedResponse)))

        val connector = new CisPayePasConnector(mockHttpClient, mockConfig)
        connector.hasPayeClient(testRequest)(customHc).futureValue

        verify(mockHttpClient, times(1)).post(any())(any())
      }
    }

    "authoriseCisAgent" - {

      val testRequest = AgentAuthoriseRequest(hmrcOfficeNumber = "754", schemeReferenceNumber = "EZ00100")

      def mocks(result: Future[Either[uk.gov.hmrc.http.UpstreamErrorResponse, AgentAuthoriseResponse]]) = {
        val mockHttpClient = mock[HttpClientV2]
        val mockConfig = mock[ServicesConfig]
        val mockRequestBuilder = mock[RequestBuilder]

        when(mockConfig.baseUrl("cis-paye-penalties-and-appeals")).thenReturn(testBackendUrl)
        when(mockHttpClient.post(any())(any())).thenReturn(mockRequestBuilder)
        when(mockRequestBuilder.withBody(any())(any(), any(), any())).thenReturn(mockRequestBuilder)
        when(mockRequestBuilder.execute[Either[uk.gov.hmrc.http.UpstreamErrorResponse, AgentAuthoriseResponse]](any(), any()))
          .thenReturn(result)
        new CisPayePasConnector(mockHttpClient, mockConfig)
      }

      "must return AgentAuthoriseResponse with authorised true when request is successful" in {
        val connector = mocks(Future.successful(Right(AgentAuthoriseResponse(authorised = true))))

        connector.authoriseCisAgent(testRequest).futureValue mustBe AgentAuthoriseResponse(authorised = true)
      }

      "must return AgentAuthoriseResponse with authorised false and the reason when request is successful" in {
        val expected = AgentAuthoriseResponse(authorised = false, reason = Some("NoClientRelationship"))
        val connector = mocks(Future.successful(Right(expected)))

        connector.authoriseCisAgent(testRequest).futureValue mustBe expected
      }

      "must handle Left response with UpstreamErrorResponse" in {
        val upstreamError = uk.gov.hmrc.http.UpstreamErrorResponse("Forbidden", 403)
        val connector = mocks(Future.successful(Left(upstreamError)))

        whenReady(connector.authoriseCisAgent(testRequest).failed) { exception =>
          exception mustBe upstreamError
        }
      }

      "must handle general exceptions" in {
        val connector = mocks(Future.failed(new RuntimeException("Connection failed")))

        whenReady(connector.authoriseCisAgent(testRequest).failed) { exception =>
          exception mustBe a[RuntimeException]
          exception.getMessage mustBe "Connection failed"
        }
      }
    }

    "authorisePayeAgent" - {

      val testRequest = AgentAuthoriseRequest(hmrcOfficeNumber = "754", schemeReferenceNumber = "EZ00100")

      def mocks(result: Future[Either[uk.gov.hmrc.http.UpstreamErrorResponse, AgentAuthoriseResponse]]) = {
        val mockHttpClient = mock[HttpClientV2]
        val mockConfig = mock[ServicesConfig]
        val mockRequestBuilder = mock[RequestBuilder]

        when(mockConfig.baseUrl("cis-paye-penalties-and-appeals")).thenReturn(testBackendUrl)
        when(mockHttpClient.post(any())(any())).thenReturn(mockRequestBuilder)
        when(mockRequestBuilder.withBody(any())(any(), any(), any())).thenReturn(mockRequestBuilder)
        when(mockRequestBuilder.execute[Either[uk.gov.hmrc.http.UpstreamErrorResponse, AgentAuthoriseResponse]](any(), any()))
          .thenReturn(result)
        new CisPayePasConnector(mockHttpClient, mockConfig)
      }

      "must return AgentAuthoriseResponse with authorised true when request is successful" in {
        val connector = mocks(Future.successful(Right(AgentAuthoriseResponse(authorised = true))))

        connector.authorisePayeAgent(testRequest).futureValue mustBe AgentAuthoriseResponse(authorised = true)
      }

      "must return AgentAuthoriseResponse with authorised false and the reason when request is successful" in {
        val expected = AgentAuthoriseResponse(authorised = false, reason = Some("NoClientRelationship"))
        val connector = mocks(Future.successful(Right(expected)))

        connector.authorisePayeAgent(testRequest).futureValue mustBe expected
      }

      "must handle Left response with UpstreamErrorResponse" in {
        val upstreamError = uk.gov.hmrc.http.UpstreamErrorResponse("Forbidden", 403)
        val connector = mocks(Future.successful(Left(upstreamError)))

        whenReady(connector.authorisePayeAgent(testRequest).failed) { exception =>
          exception mustBe upstreamError
        }
      }

      "must handle general exceptions" in {
        val connector = mocks(Future.failed(new RuntimeException("Connection failed")))

        whenReady(connector.authorisePayeAgent(testRequest).failed) { exception =>
          exception mustBe a[RuntimeException]
          exception.getMessage mustBe "Connection failed"
        }
      }
    }
  }
}
