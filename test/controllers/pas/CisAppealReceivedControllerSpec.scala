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
import config.FrontendAppConfig
import models.{SubmitAppealResponse, UserAnswers}
import pages.pas.SendYourAppealPage
import play.api.Application
import play.api.test.FakeRequest
import play.api.test.Helpers.*
import utils.DateTimeFormats.formatTimestamp
import views.html.pas.CisAppealReceivedView

class CisAppealReceivedControllerSpec extends SpecBase {

  "CisAppealReceived Controller" - {

    "must return OK and the correct view for a GET" in new Fixture {
      val application: Application = app()

      running(application) {
        val request = FakeRequest(GET, onPageLoadRoute)
        val view = application.injector.instanceOf[CisAppealReceivedView]
        val appConfig = application.injector.instanceOf[FrontendAppConfig]
        val result = route(application, request).value

        status(result) mustEqual OK
        contentAsString(result) mustEqual view(Service.Cis, 
          formatTimestamp(validAnswer.submissionTimestamp),
          acknowledgementRef,
          appConfig.manageCisAccountOrgUrl,
          appConfig.cisOrgGenericNoticesUrl("100", "AB123")
        )(request, messages(application)).toString
      }
    }

    "must redirect to the JourneyRecoveryController if the SendYourAppealPage answers are missing" in new Fixture {
      val application: Application = app(Some(emptyUserAnswers))

      running(application) {
        val request = FakeRequest(GET, onPageLoadRoute)
        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual journeyRecoveryRoute
      }
    }

    "must redirect to JourneyRecoveryController if no existing userAnswers data is found" in new Fixture {
      val application: Application = app(userAnswers = None)

      running(application) {
        val request = FakeRequest(GET, onPageLoadRoute)
        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual journeyRecoveryRoute
      }
    }
  }

  trait Fixture {
    val acknowledgementRef = "58S41GNKDMEQDUZ"
    val validAnswer: SubmitAppealResponse = SubmitAppealResponse(
      acknowledgementReference = acknowledgementRef,
      submissionTimestamp = "2011-05-13T15:53:36.496"
    )
    val validUserAnswers: UserAnswers = emptyUserAnswers
      .set(SendYourAppealPage, validAnswer).success.value

    def app(userAnswers: Option[UserAnswers] = Some(validUserAnswers)): Application =
      applicationBuilder(userAnswers = userAnswers).build()

    lazy val onPageLoadRoute: String = controllers.pas.routes.CisAppealReceivedController.onPageLoad(Service.Cis, None).url
    lazy val journeyRecoveryRoute: String = controllers.routes.JourneyRecoveryController.onPageLoad().url
  }
}
