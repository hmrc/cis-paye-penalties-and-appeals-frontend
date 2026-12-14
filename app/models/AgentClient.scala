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

/** Who started an agent's session and which client and service it is for. It is kept on the session record, so two tabs
  * for two clients each have their own, and a session can only be used by the agent who started it.
  */
final case class AgentClient(agentId: String, service: String, client: EmployerReference)

object AgentClient {
  implicit val format: OFormat[AgentClient] = Json.format[AgentClient]
}
