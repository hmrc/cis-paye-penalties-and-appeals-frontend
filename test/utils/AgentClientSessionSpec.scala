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

import base.SpecBase
import models.{EmployerReference, Service}
import play.api.mvc.Session

class AgentClientSessionSpec extends SpecBase {

  private val client = EmployerReference("754", "EZ00100")

  "AgentClientSession" - {

    "must give back the client for the service it was stored for" in {
      val session = Session(AgentClientSession.entries(Service.Cis, client).toMap)

      AgentClientSession.clientFor(session, Service.Cis) mustBe Some(client)
    }

    "must not give the client back for the other service" in {
      val session = Session(AgentClientSession.entries(Service.Cis, client).toMap)

      AgentClientSession.clientFor(session, Service.Paye) mustBe None
    }

    "must give nothing for an empty session" in {
      AgentClientSession.clientFor(Session(), Service.Cis) mustBe None
    }
  }
}
