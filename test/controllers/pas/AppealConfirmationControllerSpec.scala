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
import org.mockito.ArgumentMatchers.{any, eq as eqTo}
import org.mockito.Mockito.{never, times, verify, when}
import org.scalatestplus.mockito.MockitoSugar.mock
import pages.pas.SendYourAppealPage
import play.api.Application
import play.api.inject.bind
import play.api.mvc.Results.Redirect
import play.api.test.FakeRequest
import play.api.test.Helpers.*
import uk.gov.hmrc.govukfrontend.views.Aliases.*
import uk.gov.hmrc.govukfrontend.views.viewmodels.summarylist.Key
import utils.{AppealSummaries, AppealSummaryBuilder}
import views.html.pas.AppealConfirmationView

import scala.concurrent.Future

class AppealConfirmationControllerSpec extends SpecBase {

  "AppealConfirmation Controller" - {

    "must return OK and the correct view for a GET" in new Fixture {
      when(mockSummaryBuilder.build(any(), eqTo(true))(any(), any(), any()))
        .thenReturn(Future.successful(Right(expectedSummaries)))

      val application: Application = app()

      running(application) {
        val request = FakeRequest(GET, onPageLoadRoute)
        val view = application.injector.instanceOf[AppealConfirmationView]
        val appConfig = application.injector.instanceOf[FrontendAppConfig]
        val result = route(application, request).value

        status(result) mustEqual OK
        contentAsString(result) mustEqual view(Service.Cis, 
          expectedSummaries.penaltyDetailsSummaryList,
          expectedSummaries.answersSummaryList,
          expectedTimeAndDate,
          acknowledgementRef,
          appConfig.manageCisAccountOrgUrl
        )(request, messages(application)).toString

        verify(mockSummaryBuilder, times(1)).build(any(), eqTo(true))(any(), any(), any())
      }
    }

    "must redirect to the JourneyRecoveryController if the appeal summary builder returns a Left redirect" in new Fixture {
      val application: Application = app()

      running(application) {
        when(mockSummaryBuilder.build(any(), eqTo(true))(any(), any(), any()))
          .thenReturn(Future.successful(Left(Redirect(controllers.routes.JourneyRecoveryController.onPageLoad().url))))

        val request = FakeRequest(GET, onPageLoadRoute)
        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual journeyRecoveryRoute

        verify(mockSummaryBuilder, times(1)).build(any(), eqTo(true))(any(), any(), any())
      }
    }

    "must redirect to the JourneyRecoveryController if the appeal summary builder returns an error" in new Fixture {
      val application: Application = app()

      running(application) {
        when(mockSummaryBuilder.build(any(), eqTo(true))(any(), any(), any()))
          .thenReturn(Future.failed(new RuntimeException("boom")))

        val request = FakeRequest(GET, onPageLoadRoute)
        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual journeyRecoveryRoute

        verify(mockSummaryBuilder, times(1)).build(any(), eqTo(true))(any(), any(), any())
      }
    }

    "must redirect to the JourneyRecoveryController and never call the builder if the SendYourAppealPage answers are missing" in new Fixture {
      val application: Application = app(Some(emptyUserAnswers))

      running(application) {
        val request = FakeRequest(GET, onPageLoadRoute)
        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual journeyRecoveryRoute

        verify(mockSummaryBuilder, never()).build(any(), eqTo(true))(any(), any(), any())
      }
    }

    "must redirect to JourneyRecoveryController if no existing userAnswers data is found" in new Fixture {
      val application: Application = app(userAnswers = None)

      running(application) {
        val request = FakeRequest(GET, onPageLoadRoute)
        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual journeyRecoveryRoute

        verify(mockSummaryBuilder, never()).build(any(), any())(any(), any(), any())
      }
    }
  }

  trait Fixture {
    val acknowledgementRef = "58S41GNKDMEQDUZ"
    val expectedTimeAndDate: Seq[String] = Seq("3:53pm", "13 May 2011")
    val validAnswer: SubmitAppealResponse = SubmitAppealResponse(
      acknowledgementReference = acknowledgementRef,
      submissionTimestamp = "2011-05-13T15:53:36.496"
    )
    val validUserAnswers: UserAnswers = emptyUserAnswers
      .set(SendYourAppealPage, validAnswer).success.value

    val expectedSummaries: AppealSummaries = AppealSummaries(
      penaltyDetailsSummaryList = SummaryList(List(
        SummaryListRow(Key(HtmlContent("Penalty ID")), Value(Text("100003"))),
        SummaryListRow(Key(HtmlContent("Penalty type")), Value(Text("Fixed penalty 1"))),
        SummaryListRow(Key(HtmlContent("Issue date")), Value(Text("25 October 2026"))),
        SummaryListRow(Key(HtmlContent("End of tax period")), Value(Text("1 April 2027"))),
        SummaryListRow(Key(HtmlContent("Amount")), Value(Text("£996.23")))
      )),
      answersSummaryList = SummaryList(List(
        SummaryListRow(Key(Text("Reason for appeal")), Value(HtmlContent("HMRC’s online services were unavailable"))),
        SummaryListRow(Key(Text("When did your reasonable excuse end?")), Value(Text("1 January 2025"))),
        SummaryListRow(Key(Text("Additional details")), Value(HtmlContent("dog ate homework")))
      ))
    )

    val mockSummaryBuilder: AppealSummaryBuilder = mock[AppealSummaryBuilder]

    def app(userAnswers: Option[UserAnswers] = Some(validUserAnswers)): Application =
      applicationBuilder(userAnswers = userAnswers)
        .overrides(bind[AppealSummaryBuilder].toInstance(mockSummaryBuilder))
        .build()

    lazy val onPageLoadRoute: String = routes.AppealConfirmationController.onPageLoad(Service.Cis, None).url
    lazy val journeyRecoveryRoute: String = controllers.routes.JourneyRecoveryController.onPageLoad().url
  }
}
