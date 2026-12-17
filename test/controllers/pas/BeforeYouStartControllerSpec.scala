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

package controllers.pas

import base.SpecBase
import models.Service
import play.api.test.FakeRequest
import play.api.test.Helpers.*
import views.html.pas.BeforeYouStartView

class BeforeYouStartControllerSpec extends SpecBase {

  "BeforeYouStart Controller" - {

    val penaltyId = 123L

    "must return OK and the correct view for a CIS GET" in {

      val application = applicationBuilder(userAnswers = Some(emptyUserAnswers)).build()

      running(application) {
        val request = FakeRequest(GET, routes.BeforeYouStartController.onPageLoad(Service.Cis, None, penaltyId).url)

        val result = route(application, request).value

        val view = application.injector.instanceOf[BeforeYouStartView]

        status(result) mustEqual OK
        contentAsString(result) mustEqual view(Service.Cis, "Client name")(request, messages(application)).toString
      }
    }

    "must return OK and the correct view for a PAYE GET" in {

      val application = applicationBuilder(userAnswers = Some(emptyUserAnswers)).build()

      running(application) {
        val request = FakeRequest(GET, routes.BeforeYouStartController.onPageLoad(Service.Paye, None, penaltyId).url)

        val result = route(application, request).value

        val view = application.injector.instanceOf[BeforeYouStartView]

        status(result) mustEqual OK
        contentAsString(result) mustEqual view(Service.Paye, "Client name")(request, messages(application)).toString
      }
    }
  }
}
