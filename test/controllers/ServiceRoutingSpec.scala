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

package controllers

import base.SpecBase
import play.api.test.FakeRequest
import play.api.test.Helpers.*

class ServiceRoutingSpec extends SpecBase {

  "the service root in the URL" - {

    "must serve a page on the CIS root" in {
      val application = applicationBuilder(userAnswers = Some(emptyUserAnswers)).build()

      running(application) {
        val result = route(application, FakeRequest(GET, "/appeal-a-cis-penalty/before-you-start/1")).value

        status(result) mustEqual OK
      }
    }

    "must serve a page on the PAYE root" in {
      val application = applicationBuilder(userAnswers = Some(emptyUserAnswers)).build()

      running(application) {
        val result = route(application, FakeRequest(GET, "/appeal-a-paye-penalty/before-you-start/1")).value

        status(result) mustEqual OK
      }
    }

    "must not serve a page on an unknown root" in {
      val application = applicationBuilder(userAnswers = Some(emptyUserAnswers)).build()

      running(application) {
        val result = route(application, FakeRequest(GET, "/appeal-a-foo-penalty/before-you-start/1")).value

        status(result) mustEqual NOT_FOUND
      }
    }
  }
}
