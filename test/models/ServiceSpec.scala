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

import base.SpecBase

class ServiceSpec extends SpecBase {

  "Service" - {

    "must have the signed off URL roots" in {
      Service.Cis.root mustEqual "appeal-a-cis-penalty"
      Service.Paye.root mustEqual "appeal-a-paye-penalty"
    }

    "must be found from its root" in {
      Service.fromRoot("appeal-a-cis-penalty") mustBe Some(Service.Cis)
      Service.fromRoot("appeal-a-paye-penalty") mustBe Some(Service.Paye)
    }

    "must not be found from an unknown root" in {
      Service.fromRoot("appeal-a-foo-penalty") mustBe None
    }

    "must bind and unbind in a path" in {
      val bindable = implicitly[play.api.mvc.PathBindable[Service]]

      bindable.bind("service", "appeal-a-paye-penalty") mustBe Right(Service.Paye)
      bindable.bind("service", "nope").isLeft mustBe true
      bindable.unbind("service", Service.Cis) mustEqual "appeal-a-cis-penalty"
    }
  }
}
