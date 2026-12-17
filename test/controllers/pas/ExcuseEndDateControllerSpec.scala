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
import forms.pas.ExcuseEndDateFormProvider
import models.WhyYouAreAppealing.{cisExcuseGroup1, cisExcuseGroup5, cisPayeExcuseGroup3, payeExcuseGroup2, payeExcuseGroup4}
import models.{CheckMode, NormalMode, Service}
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

  lazy private val cisExcuseEndDateRoute = routes.ExcuseEndDateController.onPageLoad(Service.Cis, None, NormalMode).url
  lazy private val cisExcuseEndDateRouteCheckMode = routes.ExcuseEndDateController.onPageLoad(Service.Cis, None, CheckMode).url
  lazy private val payeExcuseEndDateRoute = routes.ExcuseEndDateController.onPageLoad(Service.Paye, None, NormalMode).url
  lazy private val payeExcuseEndDateRouteCheckMode = routes.ExcuseEndDateController.onPageLoad(Service.Paye, None, CheckMode).url

  private val validAnswer = timeMachine.today
  private val userAnswersCisGroup1Reason = emptyUserAnswers.set(WhyYouAreAppealingPage, cisExcuseGroup1.head).success.value
  private val userAnswersPayeGroup2Reason = emptyUserAnswers.set(WhyYouAreAppealingPage, payeExcuseGroup2.head).success.value
  private val userAnswersGroup3Reason = emptyUserAnswers.set(WhyYouAreAppealingPage, cisPayeExcuseGroup3.head).success.value
  private val hint1Key = "hint1"
  private val hint2Key = "hint2"

  def postRequest(route: String): FakeRequest[AnyContentAsFormUrlEncoded] =
    FakeRequest(POST, route)
      .withFormUrlEncodedBody(
        "value.day" -> validAnswer.getDayOfMonth.toString,
        "value.month" -> validAnswer.getMonthValue.toString,
        "value.year" -> validAnswer.getYear.toString
      )

  "ExcuseEndDate Controller" - {

    "when service is CIS" - {

      ".onPageLoad" - {

        "must return OK and the correct view for a GET when reason for appeal is group 1" in {
          val application: Application = applicationBuilder(userAnswers = Some(userAnswersCisGroup1Reason)).build()

          running(application) {
            val request = FakeRequest(GET, cisExcuseEndDateRoute)

            val result = route(application, request).value

            val view = application.injector.instanceOf[ExcuseEndDateView]

            status(result) mustEqual OK
            contentAsString(result) mustEqual view(Service.Cis, form, hint1Key, NormalMode)(request, messages(application)).toString
          }
        }

        "must return OK and the correct view for a GET when reason for appeal is group 3" in {
          val application: Application = applicationBuilder(userAnswers = Some(userAnswersGroup3Reason)).build()

          running(application) {
            val request = FakeRequest(GET, cisExcuseEndDateRoute)

            val result = route(application, request).value

            val view = application.injector.instanceOf[ExcuseEndDateView]

            status(result) mustEqual OK
            contentAsString(result) mustEqual view(Service.Cis, form, hint2Key, NormalMode)(request, messages(application)).toString
          }
        }

        "must populate the view correctly on a GET when the question has previously been answered" in {
          val userAnswers = userAnswersCisGroup1Reason.set(ExcuseEndDatePage, validAnswer).success.value

          val application = applicationBuilder(userAnswers = Some(userAnswers)).build()

          running(application) {
            val request = FakeRequest(GET, cisExcuseEndDateRoute)

            val view = application.injector.instanceOf[ExcuseEndDateView]

            val result = route(application, request).value

            status(result) mustEqual OK
            contentAsString(result) mustEqual view(Service.Cis, form.fill(validAnswer), hint1Key, NormalMode)(request, messages(application)).toString
          }
        }

        "must redirect to why are you appealing page when reason for appeal is not group 1 or 3" in {
          val userAnswers = emptyUserAnswers.set(WhyYouAreAppealingPage, cisExcuseGroup5.head).success.value
          val application: Application = applicationBuilder(userAnswers = Some(userAnswers)).build()

          running(application) {
            val request = FakeRequest(GET, cisExcuseEndDateRoute)

            val result = route(application, request).value

            val view = application.injector.instanceOf[ExcuseEndDateView]

            status(result) mustEqual SEE_OTHER
            redirectLocation(result).value mustEqual controllers.pas.routes.WhyYouAreAppealingController.onPageLoad(Service.Cis, None, NormalMode).url
          }
        }

        "must keep the sid when redirecting to the why are you appealing page" in {
          val userAnswers = emptyUserAnswers.set(WhyYouAreAppealingPage, cisExcuseGroup5.head).success.value
          val application: Application = applicationBuilder(userAnswers = Some(userAnswers)).build()

          running(application) {
            val request = FakeRequest(GET, routes.ExcuseEndDateController.onPageLoad(Service.Cis, Some("sid-1"), NormalMode).url)

            val result = route(application, request).value

            status(result) mustEqual SEE_OTHER
            redirectLocation(result).value mustEqual controllers.pas.routes.WhyYouAreAppealingController.onPageLoad(Service.Cis, Some("sid-1"), NormalMode).url
          }
        }

        "must redirect to Journey Recovery for a GET if no existing data is found" in {
          val application = applicationBuilder(userAnswers = None).build()

          running(application) {
            val request = FakeRequest(GET, cisExcuseEndDateRoute)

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
            applicationBuilder(userAnswers = Some(userAnswersCisGroup1Reason))
              .overrides(
                bind[Navigator].toInstance(new FakeNavigator(onwardRoute)),
                bind[SessionRepository].toInstance(mockSessionRepository)
              )
              .build()

          running(application) {

            val result = route(application, postRequest(cisExcuseEndDateRoute)).value

            status(result) mustEqual SEE_OTHER
            redirectLocation(result).value mustEqual onwardRoute.url
          }
        }

        "must keep the sid in the redirect when valid data is submitted" in {

          val mockSessionRepository = mock[SessionRepository]

          when(mockSessionRepository.set(any())) thenReturn Future.successful(true)

          val application =
            applicationBuilder(userAnswers = Some(userAnswersCisGroup1Reason))
              .overrides(bind[SessionRepository].toInstance(mockSessionRepository))
              .build()

          running(application) {
            val request = FakeRequest(POST, routes.ExcuseEndDateController.onPageLoad(Service.Cis, Some("sid-1"), NormalMode).url)
                .withFormUrlEncodedBody("value.day" -> validAnswer.getDayOfMonth.toString, "value.month" -> validAnswer.getMonthValue.toString, "value.year" -> validAnswer.getYear.toString)

            val result = route(application, request).value

            status(result) mustEqual SEE_OTHER
            redirectLocation(result).value must include("sid=sid-1")
          }
        }

        "must redirect to send your appeal page when valid data is submitted in CheckMode" in {
          val mockSessionRepository = mock[SessionRepository]

          when(mockSessionRepository.set(any())) thenReturn Future.successful(true)

          val application =
            applicationBuilder(userAnswers = Some(userAnswersCisGroup1Reason))
              .overrides(
                bind[Navigator].toInstance(new FakeNavigator(onwardRoute)),
                bind[SessionRepository].toInstance(mockSessionRepository)
              )
              .build()

          running(application) {

            val result = route(application, postRequest(cisExcuseEndDateRouteCheckMode)).value

            status(result) mustEqual SEE_OTHER
            redirectLocation(result).value mustEqual onwardRoute.url
          }
        }

        "must redirect to why are you appealing page when reason for appeal is not group 1 or 3" in {
          val mockSessionRepository = mock[SessionRepository]

          when(mockSessionRepository.set(any())) thenReturn Future.successful(true)

          val userAnswers = emptyUserAnswers.set(WhyYouAreAppealingPage, cisExcuseGroup5.head).success.value

          val application =
            applicationBuilder(userAnswers = Some(userAnswers))
              .overrides(
                bind[Navigator].toInstance(new FakeNavigator(onwardRoute)),
                bind[SessionRepository].toInstance(mockSessionRepository)
              )
              .build()

          running(application) {

            val result = route(application, postRequest(cisExcuseEndDateRoute)).value

            status(result) mustEqual SEE_OTHER
            redirectLocation(result).value mustEqual controllers.pas.routes.WhyYouAreAppealingController.onPageLoad(Service.Cis, None, NormalMode).url
          }
        }

        "must return a Bad Request and errors when invalid data is submitted" in {
          val application = applicationBuilder(userAnswers = Some(userAnswersCisGroup1Reason)).build()

          val request =
            FakeRequest(POST, cisExcuseEndDateRoute)
              .withFormUrlEncodedBody(("value", "invalid value"))

          running(application) {
            val boundForm = form.bind(Map("value" -> "invalid value"))

            val view = application.injector.instanceOf[ExcuseEndDateView]

            val result = route(application, request).value

            status(result) mustEqual BAD_REQUEST
            contentAsString(result) mustEqual view(Service.Cis, boundForm, hint1Key, NormalMode)(request, messages(application)).toString
          }
        }

        "must redirect to Journey Recovery for a POST if no existing data is found" in {
          val application = applicationBuilder(userAnswers = None).build()

          running(application) {

            val result = route(application, postRequest(cisExcuseEndDateRoute)).value

            status(result) mustEqual SEE_OTHER
            redirectLocation(result).value mustEqual controllers.routes.JourneyRecoveryController.onPageLoad().url
          }
        }
      }
    }

    "when service is PAYE" - {

      ".onPageLoad" - {

        "must return OK and the correct view for a GET when reason for appeal is group 2" in {
          val application: Application = applicationBuilder(userAnswers = Some(userAnswersPayeGroup2Reason)).build()

          running(application) {
            val request = FakeRequest(GET, payeExcuseEndDateRoute)

            val result = route(application, request).value

            val view = application.injector.instanceOf[ExcuseEndDateView]

            status(result) mustEqual OK
            contentAsString(result) mustEqual view(Service.Paye, form, hint1Key, NormalMode)(request, messages(application)).toString
          }
        }

        "must return OK and the correct view for a GET when reason for appeal is group 3" in {
          val application: Application = applicationBuilder(userAnswers = Some(userAnswersGroup3Reason)).build()

          running(application) {
            val request = FakeRequest(GET, payeExcuseEndDateRoute)

            val result = route(application, request).value

            val view = application.injector.instanceOf[ExcuseEndDateView]

            status(result) mustEqual OK
            contentAsString(result) mustEqual view(Service.Paye, form, hint2Key, NormalMode)(request, messages(application)).toString
          }
        }

        "must populate the view correctly on a GET when the question has previously been answered" in {
          val userAnswers = userAnswersPayeGroup2Reason.set(ExcuseEndDatePage, validAnswer).success.value

          val application = applicationBuilder(userAnswers = Some(userAnswers)).build()

          running(application) {
            val request = FakeRequest(GET, payeExcuseEndDateRoute)

            val view = application.injector.instanceOf[ExcuseEndDateView]

            val result = route(application, request).value

            status(result) mustEqual OK
            contentAsString(result) mustEqual view(Service.Paye, form.fill(validAnswer), hint1Key, NormalMode)(request, messages(application)).toString
          }
        }

        "must redirect to why are you appealing page when reason for appeal is not group 2 or 3" in {
          val userAnswers = emptyUserAnswers.set(WhyYouAreAppealingPage, payeExcuseGroup4.head).success.value
          val application: Application = applicationBuilder(userAnswers = Some(userAnswers)).build()

          running(application) {
            val request = FakeRequest(GET, payeExcuseEndDateRoute)

            val result = route(application, request).value

            val view = application.injector.instanceOf[ExcuseEndDateView]

            status(result) mustEqual SEE_OTHER
            redirectLocation(result).value mustEqual controllers.pas.routes.WhyYouAreAppealingController.onPageLoad(Service.Paye, None, NormalMode).url
          }
        }

        "must redirect to Journey Recovery for a GET if no existing data is found" in {
          val application = applicationBuilder(userAnswers = None).build()

          running(application) {
            val request = FakeRequest(GET, payeExcuseEndDateRoute)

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
            applicationBuilder(userAnswers = Some(userAnswersPayeGroup2Reason))
              .overrides(
                bind[Navigator].toInstance(new FakeNavigator(onwardRoute)),
                bind[SessionRepository].toInstance(mockSessionRepository)
              )
              .build()

          running(application) {

            val result = route(application, postRequest(payeExcuseEndDateRoute)).value

            status(result) mustEqual SEE_OTHER
            redirectLocation(result).value mustEqual onwardRoute.url
          }
        }

        "must redirect to send your appeal page when valid data is submitted in CheckMode" in {
          val mockSessionRepository = mock[SessionRepository]

          when(mockSessionRepository.set(any())) thenReturn Future.successful(true)

          val application =
            applicationBuilder(userAnswers = Some(userAnswersPayeGroup2Reason))
              .overrides(
                bind[Navigator].toInstance(new FakeNavigator(onwardRoute)),
                bind[SessionRepository].toInstance(mockSessionRepository)
              )
              .build()

          running(application) {

            val result = route(application, postRequest(payeExcuseEndDateRouteCheckMode)).value

            status(result) mustEqual SEE_OTHER
            redirectLocation(result).value mustEqual onwardRoute.url
          }
        }

        "must redirect to why are you appealing page when reason for appeal is not group 2 or 3" in {
          val mockSessionRepository = mock[SessionRepository]

          when(mockSessionRepository.set(any())) thenReturn Future.successful(true)

          val userAnswers = emptyUserAnswers.set(WhyYouAreAppealingPage, payeExcuseGroup4.head).success.value

          val application =
            applicationBuilder(userAnswers = Some(userAnswers))
              .overrides(
                bind[Navigator].toInstance(new FakeNavigator(onwardRoute)),
                bind[SessionRepository].toInstance(mockSessionRepository)
              )
              .build()

          running(application) {

            val result = route(application, postRequest(payeExcuseEndDateRoute)).value

            status(result) mustEqual SEE_OTHER
            redirectLocation(result).value mustEqual controllers.pas.routes.WhyYouAreAppealingController.onPageLoad(Service.Paye, None, NormalMode).url
          }
        }

        "must return a Bad Request and errors when invalid data is submitted" in {
          val application = applicationBuilder(userAnswers = Some(userAnswersPayeGroup2Reason)).build()

          val request =
            FakeRequest(POST, payeExcuseEndDateRoute)
              .withFormUrlEncodedBody(("value", "invalid value"))

          running(application) {
            val boundForm = form.bind(Map("value" -> "invalid value"))

            val view = application.injector.instanceOf[ExcuseEndDateView]

            val result = route(application, request).value

            status(result) mustEqual BAD_REQUEST
            contentAsString(result) mustEqual view(Service.Paye, boundForm, hint1Key, NormalMode)(request, messages(application)).toString
          }
        }

        "must redirect to Journey Recovery for a POST if no existing data is found" in {
          val application = applicationBuilder(userAnswers = None).build()

          running(application) {

            val result = route(application, postRequest(payeExcuseEndDateRoute)).value

            status(result) mustEqual SEE_OTHER
            redirectLocation(result).value mustEqual controllers.routes.JourneyRecoveryController.onPageLoad().url
          }
        }
      }
    }
  }
}
