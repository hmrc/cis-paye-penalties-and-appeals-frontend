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

package services

import base.SpecBase
import models.*
import models.WhyYouAreAppealing.*
import pages.pas.*

import java.time.LocalDate

class CisAppealAPenaltyServiceGuardSpec extends SpecBase {

  private val service = new CisAppealAPenaltyServiceGuard()

  private val getAppealablePenaltyResponse = GetAppealablePenaltyResponse(
    issueDate = LocalDate.of(2026, 1, 1),
    taxPeriodEndDate = LocalDate.of(2026, 4, 1),
    penaltyType = "CIS3",
    penaltyAmount = BigDecimal(100.00)
  )
  
  private val penaltyId = 1L
  private val excuseEndDate = LocalDate.of(2020, 1, 24)
  private val additionalDetails = "Some details"

  "CisAppealAPenaltyServiceGuard" - {

    "buildSubmissionRequest" - {

      "when the user is an agent" - {

        "must send Agent as the appellant type" in {
          val reasonForAppeal = cisExcuseGroup1.head
          val userAnswers = emptyUserAnswers.copy(penaltyId = Some(penaltyId))
            .set(WhyYouAreAppealingPage, reasonForAppeal).success.value
            .set(ExcuseEndDatePage, excuseEndDate).success.value
            .set(AdditionalDetailsPage, additionalDetails).success.value
          val result = service.buildSubmissionRequest(penaltyId, getAppealablePenaltyResponse, userAnswers, isAgent = true)

          result.map(_.appellantType) mustBe Right("Agent")
        }

        "must send the client's office number and reference" in {
          val reasonForAppeal = cisExcuseGroup1.head
          val userAnswers = emptyUserAnswers.copy(penaltyId = Some(penaltyId))
            .set(WhyYouAreAppealingPage, reasonForAppeal).success.value
            .set(ExcuseEndDatePage, excuseEndDate).success.value
            .set(AdditionalDetailsPage, additionalDetails).success.value
          val client = EmployerReference("754", "EZ00100")
          val result = service.buildSubmissionRequest(penaltyId, getAppealablePenaltyResponse, userAnswers, isAgent = true, client = Some(client))

          result.map(_.hmrcOfficeNumber) mustBe Right(Some("754"))
          result.map(_.schemeReferenceNumber) mustBe Right(Some("EZ00100"))
        }
      }

      "when the user is not an agent" - {

        "must not send an office number or reference, even if a client is passed" in {
          val reasonForAppeal = cisExcuseGroup1.head
          val userAnswers = emptyUserAnswers.copy(penaltyId = Some(penaltyId))
            .set(WhyYouAreAppealingPage, reasonForAppeal).success.value
            .set(ExcuseEndDatePage, excuseEndDate).success.value
            .set(AdditionalDetailsPage, additionalDetails).success.value
          val result = service.buildSubmissionRequest(penaltyId, getAppealablePenaltyResponse, userAnswers, client = Some(EmployerReference("754", "EZ00100")))

          result.map(_.hmrcOfficeNumber) mustBe Right(None)
          result.map(_.schemeReferenceNumber) mustBe Right(None)
        }
      }

      "when reason for appeal is excuse group 1" - {

        "must return a Right(SubmitAppealRequest) when valid data is passed" in {
          val reasonForAppeal = cisExcuseGroup1.head
          val userAnswers = emptyUserAnswers.copy(penaltyId = Some(penaltyId))
            .set(WhyYouAreAppealingPage, reasonForAppeal).success.value
            .set(ExcuseEndDatePage, excuseEndDate).success.value
            .set(AdditionalDetailsPage, additionalDetails).success.value
          val result = service.buildSubmissionRequest(penaltyId, getAppealablePenaltyResponse, userAnswers)

          val expectedSubmitAppealRequest = SubmitAppealRequest(
            penaltyType = "C",
            penaltyId = penaltyId,
            additionalInformation = Some(additionalDetails),
            reasonCode = reasonForAppeal.toString,
            excuseEndDate = Some(excuseEndDate),
            appellantType = "Contractor"
          )

          result mustBe Right(expectedSubmitAppealRequest)
        }

        "must return a Left(SubmissionRequestError) when excuse end date is missing" in {
          val reasonForAppeal = cisExcuseGroup1.head
          val userAnswers = emptyUserAnswers.copy(penaltyId = Some(penaltyId))
            .set(WhyYouAreAppealingPage, reasonForAppeal).success.value
            .set(AdditionalDetailsPage, additionalDetails).success.value
          val result = service.buildSubmissionRequest(penaltyId, getAppealablePenaltyResponse, userAnswers)

          result mustBe Left(SubmissionRequestError("Excuse end date missing"))
        }

        "must return a Left(SubmissionRequestError) when additional details is missing" in {
          val reasonForAppeal = cisExcuseGroup1.head
          val userAnswers = emptyUserAnswers.copy(penaltyId = Some(penaltyId))
            .set(WhyYouAreAppealingPage, reasonForAppeal).success.value
            .set(ExcuseEndDatePage, excuseEndDate).success.value
          val result = service.buildSubmissionRequest(penaltyId, getAppealablePenaltyResponse, userAnswers)

          result mustBe Left(SubmissionRequestError("Additional details missing"))
        }
      }

      "when reason for appeal is excuse group 5" - {

        "must return a Right(SubmitAppealRequest) when valid data is passed" in {
          val reasonForAppeal = cisExcuseGroup5.head
          val userAnswers = emptyUserAnswers.copy(penaltyId = Some(penaltyId))
            .set(WhyYouAreAppealingPage, reasonForAppeal).success.value
            .set(CisContractorEndDatePage, excuseEndDate).success.value
            .set(AdditionalDetailsPage, additionalDetails).success.value
          val result = service.buildSubmissionRequest(penaltyId, getAppealablePenaltyResponse, userAnswers)

          val expectedSubmitAppealRequest = SubmitAppealRequest(
            penaltyType = "C",
            penaltyId = penaltyId,
            additionalInformation = Some(additionalDetails),
            reasonCode = reasonForAppeal.toString,
            excuseEndDate = Some(excuseEndDate),
            appellantType = "Contractor"
          )

          result mustBe Right(expectedSubmitAppealRequest)
        }

        "must return a Left(SubmissionRequestError) when excuse end date is missing" in {
          val reasonForAppeal = cisExcuseGroup5.head
          val userAnswers = emptyUserAnswers.copy(penaltyId = Some(penaltyId))
            .set(WhyYouAreAppealingPage, reasonForAppeal).success.value
            .set(AdditionalDetailsPage, additionalDetails).success.value
          val result = service.buildSubmissionRequest(penaltyId, getAppealablePenaltyResponse, userAnswers)

          result mustBe Left(SubmissionRequestError("Excuse end date missing"))
        }

        "must return a Left(SubmissionRequestError) when additional details is missing" in {
          val reasonForAppeal = cisExcuseGroup5.head
          val userAnswers = emptyUserAnswers.copy(penaltyId = Some(penaltyId))
            .set(WhyYouAreAppealingPage, reasonForAppeal).success.value
            .set(CisContractorEndDatePage, excuseEndDate).success.value
          val result = service.buildSubmissionRequest(penaltyId, getAppealablePenaltyResponse, userAnswers)

          result mustBe Left(SubmissionRequestError("Additional details missing"))
        }
      }

      "when reason for appeal is excuse group 6" - {

        "must return a Right(SubmitAppealRequest) when valid data is passed" in {
          val reasonForAppeal = cisExcuseGroup6.head
          val userAnswers = emptyUserAnswers.copy(penaltyId = Some(penaltyId))
            .set(WhyYouAreAppealingPage, reasonForAppeal).success.value
            .set(FileReturnDatePage, excuseEndDate).success.value
            .set(AdditionalDetailsPage, additionalDetails).success.value
          val result = service.buildSubmissionRequest(penaltyId, getAppealablePenaltyResponse, userAnswers)

          val expectedSubmitAppealRequest = SubmitAppealRequest(
            penaltyType = "C",
            penaltyId = penaltyId,
            additionalInformation = Some(additionalDetails),
            reasonCode = reasonForAppeal.toString,
            excuseEndDate = Some(excuseEndDate),
            appellantType = "Contractor"
          )

          result mustBe Right(expectedSubmitAppealRequest)
        }

        "must return a Left(SubmissionRequestError) when excuse end date is missing" in {
          val reasonForAppeal = cisExcuseGroup6.head
          val userAnswers = emptyUserAnswers.copy(penaltyId = Some(penaltyId))
            .set(WhyYouAreAppealingPage, reasonForAppeal).success.value
            .set(AdditionalDetailsPage, additionalDetails).success.value
          val result = service.buildSubmissionRequest(penaltyId, getAppealablePenaltyResponse, userAnswers)

          result mustBe Left(SubmissionRequestError("Excuse end date missing"))
        }

        "must return a Left(SubmissionRequestError) when additional details is missing" in {
          val reasonForAppeal = cisExcuseGroup6.head
          val userAnswers = emptyUserAnswers.copy(penaltyId = Some(penaltyId))
            .set(WhyYouAreAppealingPage, reasonForAppeal).success.value
            .set(FileReturnDatePage, excuseEndDate).success.value
          val result = service.buildSubmissionRequest(penaltyId, getAppealablePenaltyResponse, userAnswers)

          result mustBe Left(SubmissionRequestError("Additional details missing"))
        }
      }

      "when reason for appeal is excuse group 3" - {

        "must return a Right(SubmitAppealRequest) when valid data is passed and excuse end date is known" in {
          val reasonForAppeal = cisPayeExcuseGroup3.head
          val userAnswers = emptyUserAnswers.copy(penaltyId = Some(penaltyId))
            .set(WhyYouAreAppealingPage, reasonForAppeal).success.value
            .set(ExcuseEndDateKnownPage, true).success.value
            .set(ExcuseEndDatePage, excuseEndDate).success.value
            .set(AdditionalDetailsPage, additionalDetails).success.value
          val result = service.buildSubmissionRequest(penaltyId, getAppealablePenaltyResponse, userAnswers)

          val expectedSubmitAppealRequest = SubmitAppealRequest(
            penaltyType = "C",
            penaltyId = penaltyId,
            additionalInformation = Some(additionalDetails),
            reasonCode = reasonForAppeal.toString,
            excuseEndDate = Some(excuseEndDate),
            appellantType = "Contractor"
          )

          result mustBe Right(expectedSubmitAppealRequest)
        }

        "must return a Right(SubmitAppealRequest) when valid data is passed and excuse end date is not known" in {
          val reasonForAppeal = cisPayeExcuseGroup3.head
          val userAnswers = emptyUserAnswers.copy(penaltyId = Some(penaltyId))
            .set(WhyYouAreAppealingPage, reasonForAppeal).success.value
            .set(ExcuseEndDateKnownPage, false).success.value
            .set(AdditionalDetailsPage, additionalDetails).success.value
          val result = service.buildSubmissionRequest(penaltyId, getAppealablePenaltyResponse, userAnswers)

          val expectedSubmitAppealRequest = SubmitAppealRequest(
            penaltyType = "C",
            penaltyId = penaltyId,
            additionalInformation = Some(additionalDetails),
            reasonCode = reasonForAppeal.toString,
            excuseEndDate = None,
            appellantType = "Contractor"
          )

          result mustBe Right(expectedSubmitAppealRequest)
        }

        "must return a Left(SubmissionRequestError) when excuse end date known is missing" in {
          val reasonForAppeal = cisPayeExcuseGroup3.head
          val userAnswers = emptyUserAnswers.copy(penaltyId = Some(penaltyId))
            .set(WhyYouAreAppealingPage, reasonForAppeal).success.value
            .set(ExcuseEndDatePage, excuseEndDate).success.value
            .set(AdditionalDetailsPage, additionalDetails).success.value
          val result = service.buildSubmissionRequest(penaltyId, getAppealablePenaltyResponse, userAnswers)

          result mustBe Left(SubmissionRequestError("Excuse end date known missing"))
        }

        "must return a Left(SubmissionRequestError) when additional details is missing" in {
          val reasonForAppeal = cisPayeExcuseGroup3.head
          val userAnswers = emptyUserAnswers.copy(penaltyId = Some(penaltyId))
            .set(WhyYouAreAppealingPage, reasonForAppeal).success.value
            .set(ExcuseEndDateKnownPage, true).success.value
            .set(ExcuseEndDatePage, excuseEndDate).success.value
          val result = service.buildSubmissionRequest(penaltyId, getAppealablePenaltyResponse, userAnswers)

          result mustBe Left(SubmissionRequestError("Additional details missing"))
        }

        "must return a Left(SubmissionRequestError) when excuse end date is missing" in {
          val reasonForAppeal = cisPayeExcuseGroup3.head
          val userAnswers = emptyUserAnswers.copy(penaltyId = Some(penaltyId))
            .set(WhyYouAreAppealingPage, reasonForAppeal).success.value
            .set(ExcuseEndDateKnownPage, true).success.value
            .set(AdditionalDetailsPage, additionalDetails).success.value
          val result = service.buildSubmissionRequest(penaltyId, getAppealablePenaltyResponse, userAnswers)

          result mustBe Left(SubmissionRequestError("Excuse end date missing"))
        }
      }

      "when reason for appeal is excuse group 7" - {

        "must return a Right(SubmitAppealRequest) when valid data is passed" in {
          val reasonForAppeal = cisExcuseGroup7.head
          val userAnswers = emptyUserAnswers.copy(penaltyId = Some(penaltyId))
            .set(WhyYouAreAppealingPage, reasonForAppeal).success.value
          val result = service.buildSubmissionRequest(penaltyId, getAppealablePenaltyResponse, userAnswers)

          val expectedSubmitAppealRequest = SubmitAppealRequest(
            penaltyType = "C",
            penaltyId = penaltyId,
            additionalInformation = None,
            reasonCode = reasonForAppeal.toString,
            excuseEndDate = None,
            appellantType = "Contractor"
          )

          result mustBe Right(expectedSubmitAppealRequest)
        }
      }

      "must return a Left(SubmissionRequestError)" - {

        "when penalty ID is outside of range" in {
          val result = service.buildSubmissionRequest(6000000001L, getAppealablePenaltyResponse, emptyUserAnswers)
          result mustBe Left(SubmissionRequestError("penaltyId is invalid"))
        }

        "when penalty type is invalid" in {
          val response = getAppealablePenaltyResponse.copy(penaltyType = "invalid")
          val result = service.buildSubmissionRequest(penaltyId, response, emptyUserAnswers)
          result mustBe Left(SubmissionRequestError("Invalid penalty type"))
        }

        "when reason for appeal is missing" in {
          val result = service.buildSubmissionRequest(penaltyId, getAppealablePenaltyResponse, emptyUserAnswers)
          result mustBe Left(SubmissionRequestError("Reason for appeal missing"))
        }

        "when reason for appeal is invalid" in {
          val userAnswers = emptyUserAnswers
            .set(WhyYouAreAppealingPage, WhyYouAreAppealing.Divider).success.value
          val result = service.buildSubmissionRequest(penaltyId, getAppealablePenaltyResponse, userAnswers)
          result mustBe Left(SubmissionRequestError("Invalid reason for appeal"))
        }
      }
    }
  }
}
