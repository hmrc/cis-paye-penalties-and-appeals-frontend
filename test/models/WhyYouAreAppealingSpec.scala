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
import models.WhyYouAreAppealing.{Divider, FiledReturnOnTime, FireFlood, NoneOfThese, SomeoneDied}
import org.scalacheck.Arbitrary.arbitrary
import org.scalacheck.Gen
import org.scalatestplus.scalacheck.ScalaCheckPropertyChecks
import org.scalatest.freespec.AnyFreeSpec
import org.scalatest.matchers.must.Matchers
import org.scalatest.OptionValues
import play.api.i18n.Messages
import play.api.libs.json.{JsError, JsString, Json}
import uk.gov.hmrc.govukfrontend.views.Aliases.{Hint, RadioItem, Text}

class WhyYouAreAppealingSpec extends AnyFreeSpec with Matchers with ScalaCheckPropertyChecks with OptionValues with SpecBase {

  "WhyYouAreAppealing" - {

    "must deserialise valid values" in {

      val gen = Gen.oneOf(WhyYouAreAppealing.values)

      forAll(gen) {
        whyYouAreAppealing =>

          JsString(whyYouAreAppealing.toString).validate[WhyYouAreAppealing].asOpt.value mustEqual whyYouAreAppealing
      }
    }

    "must fail to deserialise invalid values" in {

      val gen = arbitrary[String] suchThat (!WhyYouAreAppealing.values.map(_.toString).contains(_))

      forAll(gen) {
        invalidValue =>

          JsString(invalidValue).validate[WhyYouAreAppealing] mustEqual JsError("error.invalid")
      }
    }

    "must serialise" in {

      val gen = Gen.oneOf(WhyYouAreAppealing.values)

      forAll(gen) {
        whyYouAreAppealing =>

          Json.toJson(whyYouAreAppealing) mustEqual JsString(whyYouAreAppealing.toString)
      }
    }

    ".fromConfigCodes" - {

      "must map valid codes in order and append Divider and NoneOfThese at the end" in {
        val result = WhyYouAreAppealing.fromConfigCode(Seq("3", "17", "5", "6"))

        result mustEqual Seq(
          SomeoneDied,
          FiledReturnOnTime,
          FireFlood,
          Divider,
          NoneOfThese
        )
      }

      "must ignore invalid codes" in {
        val result = WhyYouAreAppealing.fromConfigCode(Seq("3", "999", "5"))

        result mustEqual Seq(
          SomeoneDied,
          FiledReturnOnTime,
          Divider,
          NoneOfThese
        )
      }
    }

    ".options" - {

      "must build RadioItems with divider and a hint for NoneOfThese" in {
        val app = applicationBuilder().build()
        implicit val msgs: Messages = messages(app)

        val reasons = Seq(SomeoneDied, FiledReturnOnTime, Divider, NoneOfThese)
        val result = WhyYouAreAppealing.options(reasons)(msgs)

        result mustEqual Seq(
          RadioItem(
            content = Text(msgs("whyYouAreAppealing.3")),
            value   = Some("3"),
            id      = Some("value_0")
          ),
          RadioItem(
            content = Text(msgs("whyYouAreAppealing.5")),
            value   = Some("5"),
            id      = Some("value_1")
          ),
          RadioItem(
            content = Text(msgs("site.or")),
            id      = Some("value_2"),
            divider = Some(msgs("site.or"))
          ),
          RadioItem(
            content = Text(msgs("whyYouAreAppealing.17")),
            value   = Some("17"),
            id      = Some("value_3"),
            hint    = Some(Hint(content = Text(msgs("whyYouAreAppealing.17.hint"))))
          )
        )
      }
    }
  }
}
