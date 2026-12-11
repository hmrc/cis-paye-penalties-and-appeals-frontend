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

import models.{EmployerReference, Service}
import play.api.mvc.Session

/** The client an agent is acting for, kept in the session after the agent guard passes on the entry route.
  * The service is stored with it, so a client authorised for CIS can't be used on the PAYE root.
  */
object AgentClientSession {

  private val ServiceKey      = "agentClientService"
  private val OfficeNumberKey = "agentClientOfficeNumber"
  private val ReferenceKey    = "agentClientReference"

  def entries(service: Service, client: EmployerReference): Seq[(String, String)] =
    Seq(
      ServiceKey      -> service.root,
      OfficeNumberKey -> client.hmrcOfficeNumber,
      ReferenceKey    -> client.schemeReferenceNumber
    )

  def clientFor(session: Session, service: Service): Option[EmployerReference] =
    for {
      root      <- session.get(ServiceKey) if root == service.root
      number    <- session.get(OfficeNumberKey)
      reference <- session.get(ReferenceKey)
    } yield EmployerReference(number, reference)
}
