/*
 * Copyright 2025 HM Revenue & Customs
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

package models

import org.scalatest.matchers.must.Matchers
import org.scalatest.wordspec.AnyWordSpec
import play.api.libs.json.{JsNull, JsSuccess, Json}

import java.time.LocalDate

class CisPayeModelsSpec extends AnyWordSpec with Matchers {

  "GetAppealablePenaltiesRequest" should {

    "serialize to JSON correctly" in {
      val request = GetAppealablePenaltiesRequest(
        hmrcOfficeNumber = "123",
        schemeReferenceNumber = "AB456",
        startRow = 1L,
        endRow = 10L
      )

      val json = Json.toJson(request)

      (json \ "hmrcOfficeNumber").as[String] mustBe "123"
      (json \ "schemeReferenceNumber").as[String] mustBe "AB456"
      (json \ "startRow").as[Long] mustBe 1L
      (json \ "endRow").as[Long] mustBe 10L
    }

    "deserialize from JSON correctly" in {
      val json = Json.obj(
        "hmrcOfficeNumber" -> "123",
        "schemeReferenceNumber" -> "AB456",
        "startRow" -> 1L,
        "endRow" -> 10L
      )

      val result = json.validate[GetAppealablePenaltiesRequest]

      result mustBe a[JsSuccess[_]]
      val request = result.get

      request.hmrcOfficeNumber mustBe "123"
      request.schemeReferenceNumber mustBe "AB456"
      request.startRow mustBe 1L
      request.endRow mustBe 10L
    }

    "fail to deserialize when entire request is missing" in {
      val json = Json.obj()

      val result = json.validate[GetAppealablePenaltiesRequest]

      result.isError mustBe true
    }
  }

  "GetAppealablePenaltiesResponse" should {

    "serialize to JSON correctly" in {
      val penalty1 = GetAppealablePenaltyItem(
        penaltyId = 10001,
        issueDate = LocalDate.of(2023, 1, 1),
        taxPeriodEndDate = LocalDate.of(2023, 4, 1),
        penaltyType = "CIS003",
        penaltyAmount = BigDecimal("999.23")
      )

      val penalty2 = GetAppealablePenaltyItem(
        penaltyId = 10002,
        issueDate = LocalDate.of(2025, 1, 1),
        taxPeriodEndDate = LocalDate.of(2026, 4, 1),
        penaltyType = "CIS005",
        penaltyAmount = BigDecimal("148.29")
      )

      val response = GetAppealablePenaltiesResponse(
        total = 2,
        appealablePenalties = List(penalty1, penalty2)
      )

      val json = Json.toJson(response)

      (json \ "total").as[Int] mustBe 2

      val first = (json \ "appealablePenalties" \ 0).get
      (first \ "penaltyId").as[Int] mustBe 10001
      (first \ "issueDate").as[LocalDate] mustBe LocalDate.of(2023, 1, 1)
      (first \ "taxPeriodEndDate").as[LocalDate] mustBe LocalDate.of(2023, 4, 1)
      (first \ "penaltyType").as[String] mustBe "CIS003"
      (first \ "penaltyAmount").as[BigDecimal] mustBe BigDecimal("999.23")

      val second = (json \ "appealablePenalties" \ 1).get
      (second \ "penaltyId").as[Int] mustBe 10002
      (second \ "issueDate").as[LocalDate] mustBe LocalDate.of(2025, 1, 1)
      (second \ "taxPeriodEndDate").as[LocalDate] mustBe LocalDate.of(2026, 4, 1)
      (second \ "penaltyType").as[String] mustBe "CIS005"
      (second \ "penaltyAmount").as[BigDecimal] mustBe BigDecimal("148.29")
    }

    "deserialize from JSON correctly" in {
      val json = Json.obj(
        "total" -> 2,
        "appealablePenalties" -> Json.arr(
          Json.obj(
            "penaltyId" -> 1001,
            "issueDate" -> "2026-01-15",
            "taxPeriodEndDate" -> "2025-12-05",
            "penaltyType" -> "CIS3",
            "penaltyAmount" -> 100
          ),
          Json.obj(
            "penaltyId" -> 1002,
            "issueDate" -> "2026-02-20",
            "taxPeriodEndDate" -> "2026-01-05",
            "penaltyType" -> "CIS5",
            "penaltyAmount" -> 200
          )
        )
      )

      val result = json.validate[GetAppealablePenaltiesResponse]

      result mustBe a[JsSuccess[_]]
      val response = result.get

      response.total mustBe 2
      response.appealablePenalties mustBe List(
        GetAppealablePenaltyItem(
          penaltyId = 1001,
          issueDate = LocalDate.of(2026, 1, 15),
          taxPeriodEndDate = LocalDate.of(2025, 12, 5),
          penaltyType = "CIS3",
          penaltyAmount = BigDecimal(100)
        ),
        GetAppealablePenaltyItem(
          penaltyId = 1002,
          issueDate = LocalDate.of(2026, 2, 20),
          taxPeriodEndDate = LocalDate.of(2026, 1, 5),
          penaltyType = "CIS5",
          penaltyAmount = BigDecimal(200)
        )
      )
    }

    "fail to deserialize when request is missing" in {
      val json = Json.obj()

      val result = json.validate[GetAppealablePenaltiesResponse]

      result.isError mustBe true
    }
  }

  "GetAppealablePenaltyItem" should {

    "serialize to JSON correctly" in {
      val response = GetAppealablePenaltyItem(
        penaltyId = 100000001L,
        issueDate = LocalDate.of(2023, 1, 1),
        taxPeriodEndDate = LocalDate.of(2023, 4, 1),
        penaltyType = "CIS3",
        penaltyAmount = BigDecimal(999.23)
      )

      val json = Json.toJson(response)

      (json \ "penaltyId").as[Long] mustBe 100000001L
      (json \ "issueDate").as[String] mustBe "2023-01-01"
      (json \ "taxPeriodEndDate").as[String] mustBe "2023-04-01"
      (json \ "penaltyType").as[String] mustBe "CIS3"
      (json \ "penaltyAmount").as[Double] mustBe 999.23
    }

    "deserialize from JSON correctly" in {
      val json = Json.obj(
        "penaltyId" -> 10001,
        "issueDate" -> "2023-01-01",
        "taxPeriodEndDate" -> "2023-04-01",
        "penaltyType" -> "CIS3",
        "penaltyAmount" -> 999.23
      )

      val result = json.validate[GetAppealablePenaltyItem]

      result mustBe a[JsSuccess[_]]
      result.get.penaltyId mustBe 10001L
      result.get.issueDate mustBe LocalDate.of(2023, 1, 1)
      result.get.taxPeriodEndDate mustBe LocalDate.of(2023, 4, 1)
      result.get.penaltyType mustBe "CIS3"
      result.get.penaltyAmount mustBe BigDecimal(999.23)
    }

    "fail to deserialize when type is incorrect" in {
      val json = Json.obj(
        "penaltyId" -> "10001"
      )

      val result = json.validate[GetAppealablePenaltyItem]

      result.isError mustBe true
    }
  }

  "GetAppealablePenaltyRequest" should {

    "serialize to JSON correctly" in {
      val request = GetAppealablePenaltyRequest(
        penaltyId = 1L,
        hmrcOfficeNumber = "840123",
        schemeReferenceNumber = "098345"
      )

      val json = Json.toJson(request)

      (json \ "penaltyId").as[Long] mustBe 1
      (json \ "hmrcOfficeNumber").as[String] mustBe "840123"
      (json \ "schemeReferenceNumber").as[String] mustBe "098345"
    }

    "deserialize from JSON correctly" in {
      val json = Json.obj(
        "penaltyId" -> 1,
        "hmrcOfficeNumber" -> "840123",
        "schemeReferenceNumber" -> "098345"
      )

      val result = json.validate[GetAppealablePenaltyRequest]

      result mustBe a[JsSuccess[_]]
      val request = result.get

      request.penaltyId mustBe 1
      request.hmrcOfficeNumber mustBe "840123"
      request.schemeReferenceNumber mustBe "098345"
    }

    "fail to deserialize when data is missing" in {
      val json = Json.obj(
        "hmrcOfficeNumber" -> "840123",
        "schemeReferenceNumber" -> "098345"
      )

      val result = json.validate[GetAppealablePenaltyRequest]

      result.isError mustBe true
    }
  }

  "GetAppealablePenaltyResponse" should {

    "serialize to JSON correctly" in {
      val response = GetAppealablePenaltyResponse(
        issueDate = LocalDate.of(2023, 1, 1),
        taxPeriodEndDate = LocalDate.of(2023, 4, 1),
        penaltyType = "CIS3",
        penaltyAmount = BigDecimal(999.23)
      )

      val json = Json.toJson(response)

      (json \ "issueDate").as[String] mustBe "2023-01-01"
      (json \ "taxPeriodEndDate").as[String] mustBe "2023-04-01"
      (json \ "penaltyType").as[String] mustBe "CIS3"
      (json \ "penaltyAmount").as[Double] mustBe 999.23
    }

    "deserialize from JSON correctly" in {
      val json = Json.obj(
        "issueDate" -> "2023-01-01",
        "taxPeriodEndDate" -> "2023-04-01",
        "penaltyType" -> "CIS3",
        "penaltyAmount" -> 999.23
      )

      val result = json.validate[GetAppealablePenaltyResponse]

      result mustBe a[JsSuccess[_]]
      result.get.issueDate mustBe LocalDate.of(2023, 1, 1)
      result.get.taxPeriodEndDate mustBe LocalDate.of(2023, 4, 1)
      result.get.penaltyType mustBe "CIS3"
      result.get.penaltyAmount mustBe BigDecimal(999.23)
    }

    "fail to deserialize when type is incorrect" in {
      val json = Json.obj(
        "penaltyId" -> "10001"
      )

      val result = json.validate[GetAppealablePenaltyResponse]

      result.isError mustBe true
    }
  }

  "GetTaxpayerRequest" should {

    "serialize to JSON correctly" in {
      val request = GetTaxpayerRequest(
        hmrcOfficeNumber = "123",
        schemeReferenceNumber = "AB456"
      )

      val json = Json.toJson(request)

      json mustBe Json.obj(
        "hmrcOfficeNumber" -> "123",
        "schemeReferenceNumber" -> "AB456"
      )
    }

    "deserialize from JSON correctly" in {
      val json = Json.obj(
        "hmrcOfficeNumber" -> "123",
        "schemeReferenceNumber" -> "AB456"
      )

      val result = json.validate[GetTaxpayerRequest]

      result mustBe a[JsSuccess[_]]
      result.get mustBe GetTaxpayerRequest("123", "AB456")
    }

    "fail to deserialize when hmrcOfficeNumber is missing" in {
      val json = Json.obj(
        "schemeReferenceNumber" -> "AB456"
      )

      val result = json.validate[GetTaxpayerRequest]

      result.isError mustBe true
    }

    "fail to deserialize when schemeReferenceNumber is missing" in {
      val json = Json.obj(
        "hmrcOfficeNumber" -> "123"
      )

      val result = json.validate[GetTaxpayerRequest]

      result.isError mustBe true
    }
  }

  "GetCisTaxpayerResponse" should {

    val fullResponse = GetCisTaxpayerResponse(
      uniqueId = "1000123",
      taxOfficeNumber = "123",
      taxOfficeRef = "AB456",
      aoDistrict = Some("123"),
      aoPayType = Some("P"),
      aoCheckCode = Some("X"),
      aoReference = Some("00123456"),
      validBusinessAddr = Some("Y"),
      correlation = Some("corr"),
      ggAgentId = Some("agent"),
      employerName1 = Some("ABC"),
      employerName2 = Some("DEF"),
      agentOwnRef = Some("own"),
      schemeName = Some("ABC Builders Ltd"),
      utr = Some("1234567890"),
      enrolledSig = Some("sig")
    )

    val fullJson = Json.obj(
      "uniqueId" -> "1000123",
      "taxOfficeNumber" -> "123",
      "taxOfficeRef" -> "AB456",
      "aoDistrict" -> "123",
      "aoPayType" -> "P",
      "aoCheckCode" -> "X",
      "aoReference" -> "00123456",
      "validBusinessAddr" -> "Y",
      "correlation" -> "corr",
      "ggAgentId" -> "agent",
      "employerName1" -> "ABC",
      "employerName2" -> "DEF",
      "agentOwnRef" -> "own",
      "schemeName" -> "ABC Builders Ltd",
      "utr" -> "1234567890",
      "enrolledSig" -> "sig"
    )

    "serialize to JSON correctly" in {
      Json.toJson(fullResponse) mustBe fullJson
    }

    "deserialize from JSON correctly" in {
      val result = fullJson.validate[GetCisTaxpayerResponse]

      result mustBe a[JsSuccess[_]]
      result.get mustBe fullResponse
    }

    "deserialize when optional fields are missing" in {
      val json = Json.obj(
        "uniqueId" -> "1000123",
        "taxOfficeNumber" -> "123",
        "taxOfficeRef" -> "AB456"
      )

      val result = json.validate[GetCisTaxpayerResponse]

      result mustBe a[JsSuccess[_]]
      result.get.uniqueId mustBe "1000123"
      result.get.schemeName mustBe None
      result.get.utr mustBe None
    }

    "deserialize when optional fields are null" in {
      val json = fullJson ++ Json.obj(
        "validBusinessAddr" -> JsNull,
        "employerName2" -> JsNull,
        "enrolledSig" -> JsNull
      )

      val result = json.validate[GetCisTaxpayerResponse]

      result mustBe a[JsSuccess[_]]
      result.get.validBusinessAddr mustBe None
      result.get.employerName2 mustBe None
      result.get.enrolledSig mustBe None
      result.get.employerName1 mustBe Some("ABC")
    }

    "not write None fields to JSON" in {
      val json = Json.toJson(fullResponse.copy(utr = None))

      (json \ "utr").toOption mustBe None
    }

    "fail to deserialize when penaltyId is missing" in {
      val result = (fullJson - "uniqueId").validate[GetCisTaxpayerResponse]

      result.isError mustBe true
    }

    "fail to deserialize when taxOfficeNumber is missing" in {
      val result = (fullJson - "taxOfficeNumber").validate[GetCisTaxpayerResponse]

      result.isError mustBe true
    }

    "fail to deserialize when taxOfficeRef is missing" in {
      val result = (fullJson - "taxOfficeRef").validate[GetCisTaxpayerResponse]

      result.isError mustBe true
    }

    "fail to deserialize when type is incorrect" in {
      val result = (fullJson ++ Json.obj("uniqueId" -> 1000123)).validate[GetCisTaxpayerResponse]

      result.isError mustBe true
    }
  }

  "GetPayeTaxpayerResponse" should {

    val fullResponse = GetPayeTaxpayerResponse(
      penaltyId = 1000123L,
      instanceId = 2000123L,
      hmrcOfficeNumber = "123",
      schemeReferenceNumber = "AB456",
      employerName1 = Some("ABC"),
      employerName2 = Some("DEF"),
      agentOwnRef = Some("own")
    )

    val fullJson = Json.obj(
      "penaltyId" -> 1000123,
      "instanceId" -> 2000123,
      "hmrcOfficeNumber" -> "123",
      "schemeReferenceNumber" -> "AB456",
      "employerName1" -> "ABC",
      "employerName2" -> "DEF",
      "agentOwnRef" -> "own"
    )

    "serialize to JSON correctly" in {
      val json = Json.toJson(fullResponse)

      json mustBe fullJson
      (json \ "penaltyId").as[Long] mustBe 1000123L
      (json \ "instanceId").as[Long] mustBe 2000123L
    }

    "deserialize from JSON correctly" in {
      val result = fullJson.validate[GetPayeTaxpayerResponse]

      result mustBe a[JsSuccess[_]]
      result.get mustBe fullResponse
    }

    "deserialize when optional fields are missing" in {
      val json = Json.obj(
        "penaltyId" -> 1000123,
        "instanceId" -> 2000123,
        "hmrcOfficeNumber" -> "123",
        "schemeReferenceNumber" -> "AB456"
      )

      val result = json.validate[GetPayeTaxpayerResponse]

      result mustBe a[JsSuccess[_]]
      result.get.penaltyId mustBe 1000123L
      result.get.employerName1 mustBe None
      result.get.employerName2 mustBe None
      result.get.agentOwnRef mustBe None
    }

    "deserialize when optional fields are null" in {
      val json = fullJson ++ Json.obj(
        "employerName2" -> JsNull,
        "agentOwnRef" -> JsNull
      )

      val result = json.validate[GetPayeTaxpayerResponse]

      result mustBe a[JsSuccess[_]]
      result.get.employerName2 mustBe None
      result.get.agentOwnRef mustBe None
      result.get.employerName1 mustBe Some("ABC")
    }

    "not write None fields to JSON" in {
      val json = Json.toJson(fullResponse.copy(agentOwnRef = None))

      (json \ "agentOwnRef").toOption mustBe None
    }

    "fail to deserialize when penaltyId is missing" in {
      val result = (fullJson - "penaltyId").validate[GetPayeTaxpayerResponse]

      result.isError mustBe true
    }

    "fail to deserialize when instanceId is missing" in {
      val result = (fullJson - "instanceId").validate[GetPayeTaxpayerResponse]

      result.isError mustBe true
    }

    "fail to deserialize when hmrcOfficeNumber is missing" in {
      val result = (fullJson - "hmrcOfficeNumber").validate[GetPayeTaxpayerResponse]

      result.isError mustBe true
    }

    "fail to deserialize when schemeReferenceNumber is missing" in {
      val result = (fullJson - "schemeReferenceNumber").validate[GetPayeTaxpayerResponse]

      result.isError mustBe true
    }

    "fail to deserialize when type is incorrect" in {
      val result = (fullJson ++ Json.obj("penaltyId" -> "1000123")).validate[GetPayeTaxpayerResponse]

      result.isError mustBe true
    }
  }

  "GetPenaltyAllowedRequest" should {

    "serialize to JSON correctly" in {
      val request = GetPenaltyAllowedRequest(
        hmrcOfficeNumber = 1L,
        schemeReferenceNumber = "HDZ",
        penaltyId = 1L
      )

      val json = Json.toJson(request)

      json mustBe Json.obj(
        "hmrcOfficeNumber" -> 1L,
        "schemeReferenceNumber" -> "HDZ",
        "penaltyId" -> 1L
      )
    }

    "deserialize from JSON correctly" in {
      val json = Json.obj(
        "hmrcOfficeNumber" -> 1L,
        "schemeReferenceNumber" -> "HDZ",
        "penaltyId" -> 1L
      )

      val result = json.validate[GetPenaltyAllowedRequest]

      result mustBe a[JsSuccess[_]]
      result.get mustBe GetPenaltyAllowedRequest(1L, "HDZ", 1L)
    }

    "fail to deserialize when penaltyId is missing" in {
      val json = Json.obj(
        "hmrcOfficeNumber" -> 1L,
        "schemeReferenceNumber" -> "HDZ"
      )

      val result = json.validate[GetPenaltyAllowedRequest]

      result.isError mustBe true
    }

    "fail to deserialize when hmrcOfficeNumber is missing" in {
      val json = Json.obj(
        "schemeReferenceNumber" -> "HDZ",
        "penaltyId" -> 1L
      )

      val result = json.validate[GetPenaltyAllowedRequest]

      result.isError mustBe true
    }
    "fail to deserialize when schemeReferenceNumber is missing" in {
      val json = Json.obj(
        "hmrcOfficeNumber" -> 1L,
        "penaltyId" -> 1L
      )

      val result = json.validate[GetPenaltyAllowedRequest]

      result.isError mustBe true
    }
  }

  "GetPenaltyAllowedResponse" should {

    val fullResponse = GetPenaltyAllowedResponse(
      allowed = true
    )

    val fullJson = Json.obj(
      "allowed" -> true
    )

    "serialize to JSON correctly" in {
      Json.toJson(fullResponse) mustBe fullJson
    }

    "deserialize from JSON correctly" in {
      val result = fullJson.validate[GetPenaltyAllowedResponse]

      result mustBe a[JsSuccess[_]]
      result.get mustBe fullResponse
    }

    "fail to deserialize when allowed is missing" in {
      val result = (fullJson - "allowed").validate[GetPenaltyAllowedResponse]

      result.isError mustBe true
    }


    "fail to deserialize when type is incorrect" in {
      val result = (fullJson ++ Json.obj("allowed" -> 1000123)).validate[GetPenaltyAllowedResponse]

      result.isError mustBe true
    }
  }

  "HasCisClientRequest" should {

    val fullRequest = HasCisClientRequest(
      agentDetails = AgentDetails(
        credentialId = "CRED01",
        irAgentId = "123456"
      ),
      contractorDetails = ContractorDetails(
        hmrcOfficeNumber = "754",
        schemeReferenceNumber = "EZ00100"
      )
    )

    val fullJson = Json.obj(
      "agentDetails" -> Json.obj(
        "credentialId" -> "CRED01",
        "irAgentId" -> "123456"
      ),
      "contractorDetails" -> Json.obj(
        "hmrcOfficeNumber" -> "754",
        "schemeReferenceNumber" -> "EZ00100"
      )
    )

    "serialize to JSON correctly" in {
      Json.toJson(fullRequest) mustBe fullJson
    }

    "deserialize from JSON correctly" in {
      val result = fullJson.validate[HasCisClientRequest]

      result mustBe a[JsSuccess[_]]
      result.get mustBe fullRequest
    }

    "fail to deserialize when contractorDetails is missing" in {
      val result = (fullJson - "contractorDetails").validate[HasCisClientRequest]

      result.isError mustBe true
    }

    "fail to deserialize when a nested field is missing" in {
      val json = fullJson ++ Json.obj(
        "agentDetails" -> Json.obj(
          "credentialId" -> "CRED01"
        )
      )

      val result = json.validate[HasCisClientRequest]

      result.isError mustBe true
    }

    "fail to deserialize when type is incorrect" in {
      val json = fullJson ++ Json.obj(
        "contractorDetails" -> Json.obj(
          "hmrcOfficeNumber" -> 754,
          "schemeReferenceNumber" -> "EZ00100"
        )
      )

      val result = json.validate[HasCisClientRequest]

      result.isError mustBe true
    }
  }

  "HasPayeClientRequest" should {

    val fullRequest = HasPayeClientRequest(
      agentDetails = AgentDetails(
        credentialId = "CRED01",
        irAgentId = "123456"
      ),
      employerDetails = EmployerDetails(
        hmrcOfficeNumber = "840",
        schemeReferenceNumber = "MZ00064"
      )
    )

    val fullJson = Json.obj(
      "agentDetails" -> Json.obj(
        "credentialId" -> "CRED01",
        "irAgentId" -> "123456"
      ),
      "employerDetails" -> Json.obj(
        "hmrcOfficeNumber" -> "840",
        "schemeReferenceNumber" -> "MZ00064"
      )
    )

    "serialize to JSON correctly" in {
      Json.toJson(fullRequest) mustBe fullJson
    }

    "deserialize from JSON correctly" in {
      val result = fullJson.validate[HasPayeClientRequest]

      result mustBe a[JsSuccess[_]]
      result.get mustBe fullRequest
    }

    "fail to deserialize when employerDetails is missing" in {
      val result = (fullJson - "employerDetails").validate[HasPayeClientRequest]

      result.isError mustBe true
    }

    "fail to deserialize when contractorDetails is provided instead of employerDetails" in {
      val json = (fullJson - "employerDetails") ++ Json.obj(
        "contractorDetails" -> Json.obj(
          "hmrcOfficeNumber" -> "840",
          "schemeReferenceNumber" -> "MZ00064"
        )
      )

      val result = json.validate[HasPayeClientRequest]

      result.isError mustBe true
    }

    "fail to deserialize when a nested field is missing" in {
      val json = fullJson ++ Json.obj(
        "employerDetails" -> Json.obj(
          "hmrcOfficeNumber" -> "840"
        )
      )

      val result = json.validate[HasPayeClientRequest]

      result.isError mustBe true
    }

    "fail to deserialize when the body is flat" in {
      val json = Json.obj(
        "credentialId" -> "CRED01",
        "irAgentId" -> "123456",
        "hmrcOfficeNumber" -> "840",
        "schemeReferenceNumber" -> "MZ00064"
      )

      val result = json.validate[HasPayeClientRequest]

      result.isError mustBe true
    }
  }

  "HasClientResponse" should {

    val fullResponse = HasClientResponse(
      hasClient = true
    )

    val fullJson = Json.obj(
      "hasClient" -> true
    )

    "serialize to JSON correctly when hasClient is true" in {
      Json.toJson(fullResponse) mustBe fullJson
    }

    "serialize to JSON correctly when hasClient is false" in {
      Json.toJson(HasClientResponse(hasClient = false)) mustBe Json.obj("hasClient" -> false)
    }

    "deserialize from JSON correctly" in {
      val result = fullJson.validate[HasClientResponse]

      result mustBe a[JsSuccess[_]]
      result.get mustBe fullResponse
    }

    "fail to deserialize when hasClient is missing" in {
      val result = (fullJson - "hasClient").validate[HasClientResponse]

      result.isError mustBe true
    }

    "fail to deserialize when type is incorrect" in {
      val result = (fullJson ++ Json.obj("hasClient" -> "yes")).validate[HasClientResponse]

      result.isError mustBe true
    }
  }

  "ClientListStatusRequest" should {

    "serialize to JSON correctly" in {
      val request = ClientListStatusRequest(
        credentialId = "123",
        serviceId = "CIS"
      )

      val json = Json.toJson(request)

      (json \ "credentialId").as[String] mustBe "123"
      (json \ "serviceId").as[String] mustBe "CIS"
    }

    "deserialize from JSON correctly" in {
      val json = Json.obj(
        "credentialId" -> "123",
        "serviceId" -> "CIS"
      )

      val result = json.validate[ClientListStatusRequest]

      result mustBe a[JsSuccess[_]]
      val request = result.get

      request.credentialId mustBe "123"
      request.serviceId mustBe "CIS"
    }

    "fail to deserialize when data is missing" in {
      val json = Json.obj(
        "serviceId" -> "CIS"
      )

      val result = json.validate[ClientListStatusRequest]

      result.isError mustBe true
    }
  }

  "ClientListStatusResponse" should {

    "serialize to JSON correctly" in {
      val response = ClientListStatusResponse(status = "Succeeded")

      val json = Json.toJson(response)

      (json \ "status").as[String] mustBe "Succeeded"
    }

    "deserialize from JSON correctly" in {
      val json = Json.obj("status" -> "Succeeded")

      val result = json.validate[ClientListStatusResponse]

      result mustBe a[JsSuccess[_]]
      result.get.status mustBe "Succeeded"
    }

    "fail to deserialize when data is missing" in {
      val json = Json.obj()

      val result = json.validate[ClientListStatusResponse]

      result.isError mustBe true
    }
  }

  "InitiateClientListDownloadRequest" should {

    "serialize to JSON correctly" in {
      val json = Json.toJson(InitiateClientListDownloadRequest("CIS", "123", "A1"))

      (json \ "serviceId").as[String] mustBe "CIS"
      (json \ "credentialId").as[String] mustBe "123"
      (json \ "agentId").as[String] mustBe "A1"
    }

    "deserialize from JSON correctly" in {
      val json = Json.obj("serviceId" -> "PAYE", "credentialId" -> "123", "agentId" -> "A1")

      json.validate[InitiateClientListDownloadRequest].get mustBe InitiateClientListDownloadRequest("PAYE", "123", "A1")
    }

    "fail to deserialize when agentId is missing" in {
      val json = Json.obj("serviceId" -> "CIS", "credentialId" -> "123")

      json.validate[InitiateClientListDownloadRequest].isError mustBe true
    }
  }

  "InitiateClientListDownloadResponse" should {

    "serialize to JSON correctly" in {
      val json = Json.toJson(InitiateClientListDownloadResponse(8000, Seq(1000, 2000)))

      (json \ "browserInterval").as[Int] mustBe 8000
      (json \ "businessServiceIntervals").as[Seq[Int]] mustBe Seq(1000, 2000)
    }

    "deserialize from JSON correctly" in {
      val json = Json.obj("browserInterval" -> 8000, "businessServiceIntervals" -> Json.arr(1000, 2000))

      json.validate[InitiateClientListDownloadResponse].get mustBe InitiateClientListDownloadResponse(8000, Seq(1000, 2000))
    }

    "fail to deserialize when browserInterval is missing" in {
      val json = Json.obj("businessServiceIntervals" -> Json.arr(1000))

      json.validate[InitiateClientListDownloadResponse].isError mustBe true
    }
  }

  "SubmitAppealRequest" should {

    "serialize to JSON correctly" in {
      val request = SubmitAppealRequest(
        penaltyType = "CIS3",
        penaltyId = 1,
        additionalInformation = Some("Some details"),
        reasonCode = "20",
        excuseEndDate = Some(LocalDate.of(2023, 1, 1)),
        appellantType = "contractor"
      )

      val json = Json.toJson(request)

      (json \ "penaltyType").as[String] mustBe "CIS3"
      (json \ "penaltyId").as[Long] mustBe 1
      (json \ "additionalInformation").as[String] mustBe "Some details"
      (json \ "reasonCode").as[String] mustBe "20"
      (json \ "excuseEndDate").as[LocalDate] mustBe LocalDate.of(2023, 1, 1)
      (json \ "appellantType").as[String] mustBe "contractor"
    }

    "deserialize from JSON correctly" in {
      val json = Json.obj(
        "penaltyType" -> "CIS3",
        "penaltyId" -> 1,
        "additionalInformation" -> "Some details",
        "reasonCode" -> "20",
        "excuseEndDate" -> "2023-01-01",
        "appellantType" -> "contractor"
      )

      val result = json.validate[SubmitAppealRequest]

      result mustBe a[JsSuccess[_]]
      val request = result.get

      request.penaltyType mustBe "CIS3"
      request.penaltyId mustBe 1
      request.additionalInformation mustBe Some("Some details")
      request.reasonCode mustBe "20"
      request.excuseEndDate mustBe Some(LocalDate.of(2023, 1, 1))
      request.appellantType mustBe "contractor"
    }

    "serialize the office number and reference when they are set, for an agent" in {
      val request = SubmitAppealRequest(
        penaltyType = "CIS3",
        penaltyId = 1,
        additionalInformation = Some("Some details"),
        reasonCode = "20",
        excuseEndDate = Some(LocalDate.of(2023, 1, 1)),
        appellantType = "Agent",
        hmrcOfficeNumber = Some("754"),
        schemeReferenceNumber = Some("EZ00100")
      )

      val json = Json.toJson(request)

      (json \ "appellantType").as[String] mustBe "Agent"
      (json \ "hmrcOfficeNumber").as[String] mustBe "754"
      (json \ "schemeReferenceNumber").as[String] mustBe "EZ00100"
    }

    "leave the office number and reference out of the JSON when they are not set, for a contractor" in {
      val request = SubmitAppealRequest(
        penaltyType = "CIS3",
        penaltyId = 1,
        additionalInformation = None,
        reasonCode = "20",
        excuseEndDate = None,
        appellantType = "Contractor"
      )

      val json = Json.toJson(request)

      (json \ "hmrcOfficeNumber").toOption mustBe None
      (json \ "schemeReferenceNumber").toOption mustBe None
    }

    "deserialize the office number and reference when they are present" in {
      val json = Json.obj(
        "penaltyType" -> "CIS3",
        "penaltyId" -> 1,
        "reasonCode" -> "20",
        "appellantType" -> "Agent",
        "hmrcOfficeNumber" -> "754",
        "schemeReferenceNumber" -> "EZ00100"
      )

      val request = json.validate[SubmitAppealRequest].get

      request.hmrcOfficeNumber mustBe Some("754")
      request.schemeReferenceNumber mustBe Some("EZ00100")
    }

    "deserialize with no office number or reference when they are missing" in {
      val json = Json.obj(
        "penaltyType" -> "CIS3",
        "penaltyId" -> 1,
        "reasonCode" -> "20",
        "appellantType" -> "Contractor"
      )

      val request = json.validate[SubmitAppealRequest].get

      request.hmrcOfficeNumber mustBe None
      request.schemeReferenceNumber mustBe None
    }

    "fail to deserialize when penaltyType is missing" in {
      val json = Json.obj(
        "penaltyId" -> 1,
        "additionalInformation" -> "Some details",
        "reasonCode" -> "20",
        "excuseEndDate" -> "2023-01-01",
        "appellantType" -> "contractor"
      )

      val result = json.validate[SubmitAppealRequest]

      result.isError mustBe true
    }
  }

  "SubmitAppealResponse" should {

    "serialize to JSON correctly" in {
      val receipt = SubmitAppealResponse(
        acknowledgementReference = "58S41GNKDMEQDUZ",
        submissionTimestamp = "2011-05-13T15:53:36.496"
      )

      val json = Json.toJson(receipt)

      (json \ "acknowledgementReference").as[String] mustBe "58S41GNKDMEQDUZ"
      (json \ "submissionTimestamp").as[String] mustBe "2011-05-13T15:53:36.496"
    }

    "deserialize from JSON correctly" in {
      val json = Json.obj(
        "acknowledgementReference" -> "58S41GNKDMEQDUZ",
        "submissionTimestamp" -> "2011-05-13T15:53:36.496"
      )

      val result = json.validate[SubmitAppealResponse]

      result mustBe a[JsSuccess[_]]
      val request = result.get

      request.acknowledgementReference mustBe "58S41GNKDMEQDUZ"
      request.submissionTimestamp mustBe "2011-05-13T15:53:36.496"
    }

    "fail to deserialize when data is missing" in {
      val json = Json.obj(
        "acknowledgementReference" -> "58S41GNKDMEQDUZ"
      )

      val result = json.validate[SubmitAppealResponse]

      result.isError mustBe true
    }
  }

  "AgentAuthoriseRequest" should {

    val request = AgentAuthoriseRequest(hmrcOfficeNumber = "754", schemeReferenceNumber = "EZ00100")
    val json = Json.obj("hmrcOfficeNumber" -> "754", "schemeReferenceNumber" -> "EZ00100")

    "serialize to JSON correctly" in {
      Json.toJson(request) mustBe json
    }

    "deserialize from JSON correctly" in {
      json.validate[AgentAuthoriseRequest].get mustBe request
    }

    "fail to deserialize when a field is missing" in {
      (json - "schemeReferenceNumber").validate[AgentAuthoriseRequest].isError mustBe true
    }
  }
}
