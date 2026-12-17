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

package controllers.splitter

import base.SpecBase
import controllers.actions.{FakeSplitterAction, OptionalIdentifierAction}
import models.Service
import play.api.inject.bind
import play.api.test.FakeRequest
import play.api.test.Helpers.*

class SplitterRoutingSpec extends SpecBase {

  private def buildApplication() =
    applicationBuilder(userAnswers = None)
      .overrides(bind[OptionalIdentifierAction].toInstance(new FakeSplitterAction(None, stubControllerComponents().parsers)))
      .configure("play.http.router" -> "prod.Routes")
      .build()

  "prod routes" - {

    "must send /pas paths to the splitter" in {
      val application = buildApplication()
      running(application) {
        val result = route(application, FakeRequest(GET, "/pas/cis/org/100/AB123/appeal")).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual "/pas-legacy/cis/org/100/AB123/appeal"
      }
    }

    "must send the bare /pas entry point, with and without a trailing slash, to the splitter" in {
      val application = buildApplication()
      running(application) {
        val bare  = route(application, FakeRequest(GET, "/pas")).value
        val slash = route(application, FakeRequest(GET, "/pas/")).value

        redirectLocation(bare).value mustEqual "/pas-legacy"
        redirectLocation(slash).value mustEqual "/pas-legacy"
      }
    }

    "must still serve the service routes" in {
      val application = buildApplication()
      running(application) {
        val result = route(application, FakeRequest(GET, "/cis-paye-penalties-and-appeals")).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual controllers.routes.IndexController.onPageLoad(Service.Cis).url
      }
    }
  }
}
