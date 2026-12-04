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

package utils

import models.EmployerReference
import uk.gov.hmrc.auth.core.Enrolment

object AuthUtils {

  val CisOrgEnrolmentKey           = "HMRC-CIS-ORG"
  val PayeEmployerEnrolmentKey     = "IR-PAYE"
  val AgentEnrolmentKey            = "IR-PAYE-AGENT"
  private val TaxOfficeNumberId    = "TaxOfficeNumber"
  private val TaxOfficeReferenceId = "TaxOfficeReference"
  private val AgentReferenceId     = "IRAgentReference"

  def isValidTaxOfficeNumber(taxOfficeNumber: String): Boolean =
    (taxOfficeNumber != null) && taxOfficeNumber.matches("[0-9]{3}")

  def isValidAgentReference(agentReference: String): Boolean =
    (agentReference != null) && agentReference.matches("[A-Za-z0-9]{6}")

  /** The contractor's tax office number and reference, from an activated HMRC-CIS-ORG enrolment. */
  def contractorReference(enrolments: Set[Enrolment]): Option[EmployerReference] =
    employerReference(CisOrgEnrolmentKey, enrolments)

  /** The PAYE employer's tax office number and reference, from an activated IR-PAYE enrolment. */
  def payeEmployerReference(enrolments: Set[Enrolment]): Option[EmployerReference] =
    employerReference(PayeEmployerEnrolmentKey, enrolments)

  private def employerReference(enrolmentKey: String, enrolments: Set[Enrolment]): Option[EmployerReference] =
    for {
      enrolment <- enrolments.find(_.key == enrolmentKey) if enrolment.isActivated
      number    <- enrolment.identifiers.find(_.key == TaxOfficeNumberId).map(_.value) if isValidTaxOfficeNumber(number)
      reference <- enrolment.identifiers.find(_.key == TaxOfficeReferenceId).map(_.value) if reference.trim.nonEmpty
    } yield EmployerReference(number, reference)

  /** The agent's IRAgentReference, from an activated IR-PAYE-AGENT enrolment. */
  def agentReference(enrolments: Set[Enrolment]): Option[String] =
    for {
      enrolment <- enrolments.find(_.key == AgentEnrolmentKey) if enrolment.isActivated
      reference <- enrolment.identifiers.find(_.key == AgentReferenceId).map(_.value) if isValidAgentReference(reference)
    } yield reference
}
