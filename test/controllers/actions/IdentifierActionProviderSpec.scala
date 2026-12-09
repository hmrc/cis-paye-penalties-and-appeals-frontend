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

package controllers.actions

import base.SpecBase
import models.{EmployerReference, Service}
import play.api.test.Helpers.stubControllerComponents

class IdentifierActionProviderSpec extends SpecBase {

  private val parsers = stubControllerComponents().parsers
  private val cis     = new FakeIdentifierAction(parsers, EmployerReference("100", "CIS123"))
  private val paye    = new FakePayeIdentifierAction(parsers, EmployerReference("200", "PAYE123"))
  private val provider = new IdentifierActionProvider(cis, paye)

  "IdentifierActionProvider" - {

    "must use the CIS identifier for the CIS service" in {
      provider(Service.Cis) mustBe theSameInstanceAs(cis)
    }

    "must use the PAYE identifier for the PAYE service" in {
      provider(Service.Paye) mustBe theSameInstanceAs(paye)
    }
  }
}
