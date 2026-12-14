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

/** One routes file serves both roots, so the reverse router has to build the root from the service it is given
  * and not just pick the first route. This pins that down for both services.
  */
class ReverseRoutingSpec extends SpecBase {

  "Reverse routes" - {

    "must build the CIS root when given the CIS service" in {
      routes.IndexController.onPageLoad(Service.Cis).url mustBe "/appeal-a-cis-penalty"
      pas.routes.BeforeYouStartController.onPageLoad(Service.Cis, None, 1L).url mustBe "/appeal-a-cis-penalty/before-you-start/1"
    }

    "must build the PAYE root when given the PAYE service" in {
      routes.IndexController.onPageLoad(Service.Paye).url mustBe "/appeal-a-paye-penalty"
      pas.routes.BeforeYouStartController.onPageLoad(Service.Paye, None, 1L).url mustBe "/appeal-a-paye-penalty/before-you-start/1"
    }

    "must keep the service for a route with an optional query parameter" in {
      pas.routes.AppealablePenaltiesController.onPageLoad(Service.Paye, None, Some(2)).url must startWith("/appeal-a-paye-penalty/")
      pas.routes.AppealablePenaltiesController.onPageLoad(Service.Cis, None, Some(2)).url must startWith("/appeal-a-cis-penalty/")
    }

    "must add the sid as a query parameter when there is one" in {
      pas.routes.AppealablePenaltiesController.onPageLoad(Service.Cis, Some("abc"), Some(1)).url must include("sid=abc")
      pas.routes.AppealablePenaltiesController.onPageLoad(Service.Cis, None, Some(1)).url must not include "sid="
    }
  }
}
