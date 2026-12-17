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

import models.WhyYouAreAppealing.*
import models.{EmployerReference, GetAppealablePenaltyResponse, PenaltyType, SubmitAppealRequest, UserAnswers, WhyYouAreAppealing}
import pages.QuestionPage
import pages.pas.{AdditionalDetailsPage, CisContractorEndDatePage, ExcuseEndDateKnownPage, ExcuseEndDatePage, FileReturnDatePage, WhyYouAreAppealingPage}

import java.time.LocalDate

class CisAppealAPenaltyServiceGuard {
  
  private val FILING_DEFAULT_START_RANGE: Long = 6000000000L

  def buildSubmissionRequest(
                              penaltyId: Long,
                              penaltyDetails: GetAppealablePenaltyResponse,
                              userAnswers: UserAnswers,
                              isAgent: Boolean = false,
                              client: Option[EmployerReference] = None
                            ): Either[SubmissionRequestError, SubmitAppealRequest] = {
    for {
      penaltyIdRes <- validatePenaltyId(penaltyId)
      penaltyTypeRes <- validatePenaltyType(penaltyDetails.penaltyType)
      appealDetails <- validateAppealDetails(userAnswers)
    } yield SubmitAppealRequest(
      penaltyType = penaltyTypeRes,
      penaltyId = penaltyIdRes,
      additionalInformation = appealDetails.additionalInformation,
      reasonCode = appealDetails.reasonCode,
      excuseEndDate = appealDetails.excuseEndDate,
      appellantType = if isAgent then "Agent" else "Contractor",
      hmrcOfficeNumber = if isAgent then client.map(_.hmrcOfficeNumber) else None,
      schemeReferenceNumber = if isAgent then client.map(_.schemeReferenceNumber) else None
    )
  }

  private def validatePenaltyId(penaltyId: Long): Either[SubmissionRequestError, Long] =
    if penaltyId < FILING_DEFAULT_START_RANGE then Right(penaltyId)
    else Left(SubmissionRequestError("penaltyId is invalid"))


  private def validatePenaltyType(penaltyType: String): Either[SubmissionRequestError, String] =
    PenaltyType.fromCode(penaltyType) match {
      case Some(value) => Right("C")
      case _ => Left(SubmissionRequestError("Invalid penalty type"))
    }

  private def validateAppealDetails(userAnswers: UserAnswers): Either[SubmissionRequestError, AppealDetails] =
    userAnswers.get(WhyYouAreAppealingPage).map {
      case r if cisExcuseGroup1.contains(r) => validateMandatoryAppealDetails(r.toString, userAnswers, ExcuseEndDatePage, true, true)
      case r if cisExcuseGroup5.contains(r) => validateMandatoryAppealDetails(r.toString, userAnswers, CisContractorEndDatePage, true, true)
      case r if cisExcuseGroup6.contains(r) => validateMandatoryAppealDetails(r.toString, userAnswers, FileReturnDatePage, true, true)
      case r if cisPayeExcuseGroup3.contains(r) => validateExcuseGroup3AppealDetails(r.toString, userAnswers)
      case r if cisExcuseGroup7.contains(r) => validateMandatoryAppealDetails(r.toString, userAnswers, ExcuseEndDatePage, false, false)
      case _ => Left(SubmissionRequestError("Invalid reason for appeal"))
    }.getOrElse(Left(SubmissionRequestError("Reason for appeal missing")))

  private def validateMandatoryAppealDetails(reasonCode: String, userAnswers: UserAnswers, excuseDatePage: QuestionPage[LocalDate],
                                             additionalDetailsRequired: Boolean, excuseEndDateRequired: Boolean): Either[SubmissionRequestError, AppealDetails] =
    for {
      excuseEndDate <- if excuseEndDateRequired then userAnswers.get(excuseDatePage).map(Some(_)).toRight(SubmissionRequestError("Excuse end date missing")) else Right(None)
      additionalDetails <- if additionalDetailsRequired then userAnswers.get(AdditionalDetailsPage).map(Some(_)).toRight(SubmissionRequestError("Additional details missing")) else Right(None)
    } yield AppealDetails(
      reasonCode = reasonCode, additionalInformation = additionalDetails, excuseEndDate = excuseEndDate
    )

  private def validateExcuseGroup3AppealDetails(reasonCode: String, userAnswers: UserAnswers): Either[SubmissionRequestError, AppealDetails] =
    userAnswers.get(ExcuseEndDateKnownPage).map { excuseEndDateKnown =>
      validateMandatoryAppealDetails(reasonCode, userAnswers, ExcuseEndDatePage, true, excuseEndDateKnown)
    }.getOrElse(Left(SubmissionRequestError("Excuse end date known missing")))

}

case class SubmissionRequestError(message: String)

case class AppealDetails(reasonCode: String, additionalInformation: Option[String], excuseEndDate: Option[LocalDate])
