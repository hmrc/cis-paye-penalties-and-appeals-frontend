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
import forms.pas.ExcuseEndDateFormProvider
import models.WhyYouAreAppealing.{excuseGroup1, excuseGroup3, excuseGroup5}
import models.{CheckMode, NormalMode}
import navigation.{FakeNavigator, Navigator}
import org.mockito.ArgumentMatchers.any
import org.mockito.Mockito.when
import org.scalatestplus.mockito.MockitoSugar
import pages.pas.{ExcuseEndDatePage, WhyYouAreAppealingPage}
import play.api.Application
import play.api.data.Form
import play.api.i18n.Messages
import play.api.inject.bind
import play.api.mvc.{AnyContentAsFormUrlEncoded, Call}
import play.api.test.FakeRequest
import play.api.test.Helpers.*
import repositories.SessionRepository
import utils.TimeMachine
import views.html.pas.ExcuseEndDateView

import java.time.LocalDate
import scala.concurrent.Future

class ExcuseEndDateControllerSpec extends SpecBase with MockitoSugar {

  def onwardRoute = Call("Get", "/foo")

  private implicit val msgs: Messages = stubMessages()
  private val timeMachine = TimeMachine()
  private val formProvider = new ExcuseEndDateFormProvider(timeMachine)
  private val form: Form[LocalDate] = formProvider()

  lazy private val excuseEndDateRoute = routes.ExcuseEndDateController.onPageLoad(Service.Cis, NormalMode).url
  lazy private val excuseEndDateRouteCheckMode = routes.ExcuseEndDateController.onPageLoad(Service.Cis, CheckMode).url

  private val validAnswer = timeMachine.today
  private val userAnswersGroup1Reason = emptyUserAnswers.set(WhyYouAreAppealingPage, excuseGroup1.head).success.value
  private val userAnswersGroup3Reason = emptyUserAnswers.set(WhyYouAreAppealingPage, excuseGroup3.head).success.value
  private val group1Key = "group1"
  private val group3Key = "group3"

  def postRequest(route: String): FakeRequest[AnyContentAsFormUrlEncoded] =
    FakeRequest(POST, route)
      .withFormUrlEncodedBody(
        "value.day" -> validAnswer.getDayOfMonth.toString,
        "value.month" -> validAnswer.getMonthValue.toString,
        "value.year" -> validAnswer.getYear.toString
      )

  "ExcuseEndDate Controller" - {

    ".onPageLoad" - {

      "must return OK and the correct view for a GET when reason for appeal is group 1" in {
        val application: Application = applicationBuilder(userAnswers = Some(userAnswersGroup1Reason)).build()

        running(application) {
          val request = FakeRequest(GET, excuseEndDateRoute)

          val result = route(application, request).value

          val view = application.injector.instanceOf[ExcuseEndDateView]

          status(result) mustEqual OK
          contentAsString(result) mustEqual view(Service.Cis, form, group1Key, NormalMode)(request, messages(application)).toString
        }
      }

      "must return OK and the correct view for a GET when reason for appeal is group 3" in {
        val application: Application = applicationBuilder(userAnswers = Some(userAnswersGroup3Reason)).build()

        running(application) {
          val request = FakeRequest(GET, excuseEndDateRoute)

          val result = route(application, request).value

          val view = application.injector.instanceOf[ExcuseEndDateView]

          status(result) mustEqual OK
          contentAsString(result) mustEqual view(Service.Cis, form, group3Key, NormalMode)(request, messages(application)).toString
        }
      }

      "must populate the view correctly on a GET when the question has previously been answered" in {
        val userAnswers = userAnswersGroup1Reason.set(ExcuseEndDatePage, validAnswer).success.value

        val application = applicationBuilder(userAnswers = Some(userAnswers)).build()

        running(application) {
          val request = FakeRequest(GET, excuseEndDateRoute)

          val view = application.injector.instanceOf[ExcuseEndDateView]

          val result = route(application, request).value

          status(result) mustEqual OK
          contentAsString(result) mustEqual view(Service.Cis, form.fill(validAnswer), group1Key, NormalMode)(request, messages(application)).toString
        }
      }

      "must redirect to why are you appealing page when reason for appeal is not group 1 or 3" in {
        val userAnswers = emptyUserAnswers.set(WhyYouAreAppealingPage, excuseGroup5.head).success.value
        val application: Application = applicationBuilder(userAnswers = Some(userAnswers)).build()

        running(application) {
          val request = FakeRequest(GET, excuseEndDateRoute)

          val result = route(application, request).value

          val view = application.injector.instanceOf[ExcuseEndDateView]

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual controllers.pas.routes.WhyYouAreAppealingController.onPageLoad(Service.Cis, NormalMode).url
        }
      }

      "must redirect to Journey Recovery for a GET if no existing data is found" in {
        val application = applicationBuilder(userAnswers = None).build()

        running(application) {
          val request = FakeRequest(GET, excuseEndDateRoute)

          val result = route(application, request).value

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual controllers.routes.JourneyRecoveryController.onPageLoad().url
        }
      }
    }

    ".onSubmit" - {

      "must redirect to additional details page when valid data is submitted in NormalMode" in {
        val mockSessionRepository = mock[SessionRepository]

        when(mockSessionRepository.set(any())) thenReturn Future.successful(true)

        val application =
          applicationBuilder(userAnswers = Some(userAnswersGroup1Reason))
            .overrides(
              bind[Navigator].toInstance(new FakeNavigator(onwardRoute)),
              bind[SessionRepository].toInstance(mockSessionRepository)
            )
            .build()

        running(application) {

          val result = route(application, postRequest(excuseEndDateRoute)).value

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual onwardRoute.url
        }
      }

      "must redirect to send your appeal page when valid data is submitted in CheckMode" in {
        val mockSessionRepository = mock[SessionRepository]

        when(mockSessionRepository.set(any())) thenReturn Future.successful(true)

        val application =
          applicationBuilder(userAnswers = Some(userAnswersGroup1Reason))
            .overrides(
              bind[Navigator].toInstance(new FakeNavigator(onwardRoute)),
              bind[SessionRepository].toInstance(mockSessionRepository)
            )
            .build()

        running(application) {

          val result = route(application, postRequest(excuseEndDateRouteCheckMode)).value

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual onwardRoute.url
        }
      }

      "must redirect to why are you appealing page when reason for appeal is not group 1 or 3" in {
        val mockSessionRepository = mock[SessionRepository]

        when(mockSessionRepository.set(any())) thenReturn Future.successful(true)

        val userAnswers = emptyUserAnswers.set(WhyYouAreAppealingPage, excuseGroup5.head).success.value

        val application =
          applicationBuilder(userAnswers = Some(userAnswers))
            .overrides(
              bind[Navigator].toInstance(new FakeNavigator(onwardRoute)),
              bind[SessionRepository].toInstance(mockSessionRepository)
            )
            .build()

        running(application) {

          val result = route(application, postRequest(excuseEndDateRoute)).value

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual controllers.pas.routes.WhyYouAreAppealingController.onPageLoad(Service.Cis, NormalMode).url
        }
      }

      "must return a Bad Request and errors when invalid data is submitted" in {
        val application = applicationBuilder(userAnswers = Some(userAnswersGroup1Reason)).build()

        val request =
          FakeRequest(POST, excuseEndDateRoute)
            .withFormUrlEncodedBody(("value", "invalid value"))

        running(application) {
          val boundForm = form.bind(Map("value" -> "invalid value"))

          val view = application.injector.instanceOf[ExcuseEndDateView]

          val result = route(application, request).value

          status(result) mustEqual BAD_REQUEST
          contentAsString(result) mustEqual view(Service.Cis, boundForm, group1Key, NormalMode)(request, messages(application)).toString
        }
      }

      "must redirect to Journey Recovery for a POST if no existing data is found" in {
        val application = applicationBuilder(userAnswers = None).build()

        running(application) {

          val result = route(application, postRequest(excuseEndDateRoute)).value

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual controllers.routes.JourneyRecoveryController.onPageLoad().url
        }
      }
    }
  }
}
