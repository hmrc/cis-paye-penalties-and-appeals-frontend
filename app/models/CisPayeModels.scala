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

package models

import play.api.libs.json.{Json, OFormat}

import java.time.LocalDate

case class CreateAppealRequest(penaltyId: Long)

object CreateAppealRequest {
  implicit val format: OFormat[CreateAppealRequest] = Json.format[CreateAppealRequest]
}

case class CreateAppealResponse(created: Boolean)

object CreateAppealResponse {
  implicit val format: OFormat[CreateAppealResponse] = Json.format[CreateAppealResponse]
}

case class GetAppealablePenaltiesRequest(
                                             hmrcOfficeNumber     : String,
                                             schemeReferenceNumber: String,
                                             startRow             : Long,
                                             endRow               : Long
                                           )

object GetAppealablePenaltiesRequest {
  implicit val format: OFormat[GetAppealablePenaltiesRequest] = Json.format[GetAppealablePenaltiesRequest]
}

case class GetAppealablePenaltiesResponse(
                                              total: Int,
                                              appealablePenalties: List[GetAppealablePenaltyItem]
                                            )

object GetAppealablePenaltiesResponse {
  implicit val format: OFormat[GetAppealablePenaltiesResponse] = Json.format[GetAppealablePenaltiesResponse]
}

case class GetAppealablePenaltyItem(
                                     penaltyId       : Long,
                                     issueDate       : LocalDate,
                                     taxPeriodEndDate: LocalDate,
                                     penaltyType     : String,
                                     penaltyAmount   : BigDecimal
                                   )

object GetAppealablePenaltyItem {
  implicit val format: OFormat[GetAppealablePenaltyItem] = Json.format[GetAppealablePenaltyItem]
}

case class GetAppealablePenaltyRequest(
                                           penaltyId: Long,
                                           hmrcOfficeNumber: String,
                                           schemeReferenceNumber: String
                                         )

object GetAppealablePenaltyRequest {
  implicit val format: OFormat[GetAppealablePenaltyRequest] = Json.format[GetAppealablePenaltyRequest]
}

case class GetAppealablePenaltyResponse(
                                            issueDate       : LocalDate,
                                            taxPeriodEndDate: LocalDate,
                                            penaltyType     : String,
                                            penaltyAmount   : BigDecimal
                                          )

object GetAppealablePenaltyResponse {
  implicit val format: OFormat[GetAppealablePenaltyResponse] = Json.format[GetAppealablePenaltyResponse]
}

case class GetTaxpayerRequest(
                               hmrcOfficeNumber: String,
                               schemeReferenceNumber: String
                             )

object GetTaxpayerRequest {
  implicit val format: OFormat[GetTaxpayerRequest] = Json.format[GetTaxpayerRequest]
}

case class GetCisTaxpayerResponse(
                                   uniqueId: String,
                                   taxOfficeNumber: String,
                                   taxOfficeRef: String,
                                   aoDistrict: Option[String],
                                   aoPayType: Option[String],
                                   aoCheckCode: Option[String],
                                   aoReference: Option[String],
                                   validBusinessAddr: Option[String],
                                   correlation: Option[String],
                                   ggAgentId: Option[String],
                                   employerName1: Option[String],
                                   employerName2: Option[String],
                                   agentOwnRef: Option[String],
                                   schemeName: Option[String],
                                   utr: Option[String],
                                   enrolledSig: Option[String]
                                 )

object GetCisTaxpayerResponse {
  implicit val format: OFormat[GetCisTaxpayerResponse] = Json.format[GetCisTaxpayerResponse]
}

case class GetPayeTaxpayerResponse(
                                    penaltyId: Long,
                                    instanceId: Long,
                                    hmrcOfficeNumber: String,
                                    schemeReferenceNumber: String,
                                    employerName1: Option[String],
                                    employerName2: Option[String],
                                    agentOwnRef: Option[String]
                                  )

object GetPayeTaxpayerResponse {
  implicit val format: OFormat[GetPayeTaxpayerResponse] = Json.format[GetPayeTaxpayerResponse]
}

case class GetPenaltyAllowedRequest(
                                     hmrcOfficeNumber: Long,
                                     schemeReferenceNumber: String,
                                     penaltyId: Long
                                   )

object GetPenaltyAllowedRequest {
  implicit val format: OFormat[GetPenaltyAllowedRequest] = Json.format[GetPenaltyAllowedRequest]
}

case class GetPenaltyAllowedResponse(
                                      allowed: Boolean
                                    )

object GetPenaltyAllowedResponse {
  implicit val format: OFormat[GetPenaltyAllowedResponse] = Json.format[GetPenaltyAllowedResponse]
}

case class AgentDetails(
                         credentialId: String,
                         irAgentId: String
                       )

object AgentDetails {
  implicit val format: OFormat[AgentDetails] = Json.format[AgentDetails]
}

case class ContractorDetails(
                              hmrcOfficeNumber: String,
                              schemeReferenceNumber: String
                            )

object ContractorDetails {
  implicit val format: OFormat[ContractorDetails] = Json.format[ContractorDetails]
}

case class HasCisClientRequest(
                                agentDetails: AgentDetails,
                                contractorDetails: ContractorDetails
                              )

object HasCisClientRequest {
  implicit val format: OFormat[HasCisClientRequest] = Json.format[HasCisClientRequest]
}

case class EmployerDetails(
                            hmrcOfficeNumber: String,
                            schemeReferenceNumber: String
                          )

object EmployerDetails {
  implicit val format: OFormat[EmployerDetails] = Json.format[EmployerDetails]
}

case class HasPayeClientRequest(
                                 agentDetails: AgentDetails,
                                 employerDetails: EmployerDetails
                               )

object HasPayeClientRequest {
  implicit val format: OFormat[HasPayeClientRequest] = Json.format[HasPayeClientRequest]
}

case class HasClientResponse(
                              hasClient: Boolean
                            )

object HasClientResponse {
  implicit val format: OFormat[HasClientResponse] = Json.format[HasClientResponse]
}

case class ClientListStatusRequest(credentialId: String, serviceId: String)

object ClientListStatusRequest {
  implicit val format: OFormat[ClientListStatusRequest] = Json.format[ClientListStatusRequest]
}

case class ClientListStatusResponse(status: String)

object ClientListStatusResponse {
  implicit val format: OFormat[ClientListStatusResponse] = Json.format[ClientListStatusResponse]
}

case class InitiateClientListDownloadRequest(serviceId: String, credentialId: String, agentId: String)

object InitiateClientListDownloadRequest {
  implicit val format: OFormat[InitiateClientListDownloadRequest] = Json.format[InitiateClientListDownloadRequest]
}

case class InitiateClientListDownloadResponse(browserInterval: Int, businessServiceIntervals: Seq[Int])

object InitiateClientListDownloadResponse {
  implicit val format: OFormat[InitiateClientListDownloadResponse] = Json.format[InitiateClientListDownloadResponse]
}

case class AppealSubmissionReceipt(
                                    acknowledgementReference: String,
                                    submittedAt: String
                                  )

object AppealSubmissionReceipt {
  implicit val format: OFormat[AppealSubmissionReceipt] = Json.format[AppealSubmissionReceipt]
}

case class SubmitAppealRequest(
                                penaltyType: String,
                                penaltyId: Long,
                                additionalInformation: Option[String],
                                reasonCode: String,
                                excuseEndDate: Option[LocalDate],
                                appellantType: String
                              )

object SubmitAppealRequest {
  implicit val format: OFormat[SubmitAppealRequest] = Json.format[SubmitAppealRequest]
}

case class AgentAuthoriseRequest(hmrcOfficeNumber: String, schemeReferenceNumber: String)

object AgentAuthoriseRequest {
  implicit val format: OFormat[AgentAuthoriseRequest] = Json.format[AgentAuthoriseRequest]
}

case class AgentAuthoriseResponse(authorised: Boolean, reason: Option[String] = None)

object AgentAuthoriseResponse {
  implicit val format: OFormat[AgentAuthoriseResponse] = Json.format[AgentAuthoriseResponse]
}
