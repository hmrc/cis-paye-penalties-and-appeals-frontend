package controllers.pas

import base.SpecBase
import config.FrontendAppConfig
import models.{AppealSubmissionReceipt, UserAnswers}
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
        contentAsString(result) mustEqual view(
          formatTimestamp(validAnswer.submittedAt),
          acknowledgementRef,
          appConfig.manageCisAccountOrgUrl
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
    val validAnswer: AppealSubmissionReceipt = AppealSubmissionReceipt(
      acknowledgementReference = acknowledgementRef,
      submittedAt = "2021-03-12T09:52:32.765Z"
    )
    val validUserAnswers: UserAnswers = emptyUserAnswers
      .set(SendYourAppealPage, validAnswer).success.value

    def app(userAnswers: Option[UserAnswers] = Some(validUserAnswers)): Application =
      applicationBuilder(userAnswers = userAnswers).build()

    lazy val onPageLoadRoute: String = controllers.pas.routes.CisAppealReceivedController.onPageLoad().url
    lazy val journeyRecoveryRoute: String = controllers.routes.JourneyRecoveryController.onPageLoad().url
  }
}
