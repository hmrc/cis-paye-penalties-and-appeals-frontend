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

package forms.pas

import forms.behaviours.StringFieldBehaviours
import play.api.data.FormError
import play.api.data.validation.Constraints.minLength
import play.api.data.validation.Invalid
import play.api.data.validation.Valid

class AdditionalDetailsFormProviderSpec extends StringFieldBehaviours {

  val requiredKey = "additionalDetails.error.required"
  val lengthKey = "additionalDetails.error.length"
  val maxLength = 1000

  val form = new AdditionalDetailsFormProvider()()

  ".value" - {

    val fieldName = "value"

    behave like fieldThatBindsValidData(
      form,
      fieldName,
      stringsWithMaxLength(maxLength)
    )

    behave like fieldWithMaxLength(
      form,
      fieldName,
      maxLength = maxLength,
      lengthError = FormError(fieldName, lengthKey, Seq(maxLength))
    )

    behave like mandatoryField(
      form,
      fieldName,
      requiredError = FormError(fieldName, requiredKey)
    )
  }

  ".minLength" - {
    "must reject an empty string" in {
      minLength(1, "additionalDetails.error.minLength")("") mustBe
        Invalid("additionalDetails.error.minLength", 1)
    }

    "must accept a string containing one character" in {
      minLength(1, "additionalDetails.error.minLength")("a") mustBe Valid
    }
  }
}
