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
import models.Service
import play.api.test.FakeRequest
import play.api.test.Helpers.*

class IndexControllerSpec extends SpecBase {

  "Index Controller" - {

    "must redirect to the CIS appealable penalties page for a GET on the CIS root" in {

      val application = applicationBuilder(userAnswers = None).build()

      running(application) {
        val request = FakeRequest(GET, routes.IndexController.onPageLoad(Service.Cis).url)

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual controllers.pas.routes.AppealablePenaltiesController.onPageLoad(Service.Cis, None, Some(1)).url
      }
    }

    "must redirect to the PAYE appealable penalties page for a GET on the PAYE root" in {

      val application = applicationBuilder(userAnswers = None).build()

      running(application) {
        val request = FakeRequest(GET, routes.IndexController.onPageLoad(Service.Paye).url)

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual controllers.pas.routes.AppealablePenaltiesController.onPageLoad(Service.Paye, None, Some(1)).url
      }
    }

    "must send the old entry url to the CIS root" in {

      val application = applicationBuilder(userAnswers = None).build()

      running(application) {
        val request = FakeRequest(GET, routes.IndexController.redirectToCis().url)

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual routes.IndexController.onPageLoad(Service.Cis).url
      }
    }
  }
}
