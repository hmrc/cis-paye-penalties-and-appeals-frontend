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

import models.PenaltyType.*
import org.scalatest.freespec.AnyFreeSpec
import org.scalatest.matchers.must.Matchers

class PenaltyTypeSpec extends AnyFreeSpec with Matchers {

  "PenaltyType" - {

    ".fromCode" - {

      "must return Some(CIS3) for the correct string value" in {
        PenaltyType.fromCode("CIS3") mustBe Some(CIS3)
      }

      "must return Some(CIS4) for the correct string value" in {
        PenaltyType.fromCode("CIS4") mustBe Some(CIS4)
      }

      "must return Some(CIS5) for the correct string value" in {
        PenaltyType.fromCode("CIS5") mustBe Some(CIS5)
      }

      "must return Some(CIS6) for the correct string value" in {
        PenaltyType.fromCode("CIS6") mustBe Some(CIS6)
      }

      "must return None for an invalid string value" in {
        PenaltyType.fromCode("CIS7") mustBe None
      }
    }
  }
}
