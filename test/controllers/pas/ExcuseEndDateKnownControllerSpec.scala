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
import forms.pas.ExcuseEndDateKnownFormProvider
import models.{CheckMode, NormalMode, Service, UserAnswers}
import navigation.{FakeNavigator, Navigator}
import org.mockito.ArgumentCaptor
import org.mockito.ArgumentMatchers.any
import org.mockito.Mockito.{verify, when}
import org.scalatestplus.mockito.MockitoSugar
import pages.pas.{ExcuseEndDateKnownPage, ExcuseEndDatePage}
import play.api.data.Form
import play.api.inject.bind
import play.api.mvc.{AnyContentAsFormUrlEncoded, Call}
import play.api.test.FakeRequest
import play.api.test.Helpers.*
import repositories.SessionRepository
import views.html.pas.ExcuseEndDateKnownView

import java.time.LocalDate
import scala.concurrent.Future

class ExcuseEndDateKnownControllerSpec extends SpecBase with MockitoSugar {

  def onwardRoute = Call("GET", "/foo")

  private val formProvider = new ExcuseEndDateKnownFormProvider()
  private val form: Form[Boolean] = formProvider()

  lazy private val cisExcuseEndDateKnownRoute = routes.ExcuseEndDateKnownController.onPageLoad(Service.Cis, None, NormalMode).url
  lazy private val cisExcuseEndDateKnownRouteCheckMode = routes.ExcuseEndDateKnownController.onPageLoad(Service.Cis, None, CheckMode).url
  lazy private val payeExcuseEndDateKnownRoute = routes.ExcuseEndDateKnownController.onPageLoad(Service.Paye, None, NormalMode).url
  lazy private val payeExcuseEndDateKnownRouteCheckMode = routes.ExcuseEndDateKnownController.onPageLoad(Service.Paye, None, CheckMode).url

  private val userAnswersAnsweredNo = emptyUserAnswers.set(ExcuseEndDateKnownPage, false).success.value
  private val userAnswersWithDate = emptyUserAnswers
    .set(ExcuseEndDateKnownPage, true).success.value
    .set(ExcuseEndDatePage, LocalDate.of(2026, 1, 1)).success.value

  def postRequest(route: String, value: String): FakeRequest[AnyContentAsFormUrlEncoded] =
    FakeRequest(POST, route)
      .withFormUrlEncodedBody("value" -> value)

  "ExcuseEndDateKnown Controller" - {

    "when service is CIS" - {

      ".onPageLoad" - {

        "must return OK and the correct view for a GET" in {
          val application = applicationBuilder(userAnswers = Some(emptyUserAnswers)).build()

          running(application) {
            val request = FakeRequest(GET, cisExcuseEndDateKnownRoute)

            val result = route(application, request).value

            val view = application.injector.instanceOf[ExcuseEndDateKnownView]

            status(result) mustEqual OK
            contentAsString(result) mustEqual view(Service.Cis, form, NormalMode)(request, messages(application)).toString
          }
        }

        "must populate the view correctly on a GET when the question has previously been answered" in {
          val userAnswers = emptyUserAnswers.set(ExcuseEndDateKnownPage, true).success.value

          val application = applicationBuilder(userAnswers = Some(userAnswers)).build()

          running(application) {
            val request = FakeRequest(GET, cisExcuseEndDateKnownRoute)

            val view = application.injector.instanceOf[ExcuseEndDateKnownView]

            val result = route(application, request).value

            status(result) mustEqual OK
            contentAsString(result) mustEqual view(Service.Cis, form.fill(true), NormalMode)(request, messages(application)).toString
          }
        }

        "must redirect to Journey Recovery for a GET if no existing data is found" in {
          val application = applicationBuilder(userAnswers = None).build()

          running(application) {
            val request = FakeRequest(GET, cisExcuseEndDateKnownRoute)

            val result = route(application, request).value

            status(result) mustEqual SEE_OTHER
            redirectLocation(result).value mustEqual controllers.routes.JourneyRecoveryController.onPageLoad().url
          }
        }
      }

      ".onSubmit" - {

        "must redirect to excuse end date page when yes is submitted in NormalMode" in {
          val mockSessionRepository = mock[SessionRepository]

          when(mockSessionRepository.set(any())) thenReturn Future.successful(true)

          val application =
            applicationBuilder(userAnswers = Some(emptyUserAnswers))
              .overrides(
                bind[Navigator].toInstance(new FakeNavigator(onwardRoute)),
                bind[SessionRepository].toInstance(mockSessionRepository)
              )
              .build()

          running(application) {

            val result = route(application, postRequest(cisExcuseEndDateKnownRoute, "true")).value

            status(result) mustEqual SEE_OTHER
            redirectLocation(result).value mustEqual onwardRoute.url
          }
        }

        "must redirect to additional details page when no is submitted in NormalMode" in {
          val mockSessionRepository = mock[SessionRepository]

          when(mockSessionRepository.set(any())) thenReturn Future.successful(true)

          val application =
            applicationBuilder(userAnswers = Some(emptyUserAnswers))
              .overrides(
                bind[Navigator].toInstance(new FakeNavigator(onwardRoute)),
                bind[SessionRepository].toInstance(mockSessionRepository)
              )
              .build()

          running(application) {

            val result = route(application, postRequest(cisExcuseEndDateKnownRoute, "false")).value

            status(result) mustEqual SEE_OTHER
            redirectLocation(result).value mustEqual routes.AdditionalDetailsController.onPageLoad(Service.Cis, None, NormalMode).url
          }
        }

        "must redirect to excuse end date page when yes is submitted in CheckMode and no date has been entered" in {
          val mockSessionRepository = mock[SessionRepository]

          when(mockSessionRepository.set(any())) thenReturn Future.successful(true)

          val application =
            applicationBuilder(userAnswers = Some(userAnswersAnsweredNo))
              .overrides(
                bind[Navigator].toInstance(new FakeNavigator(onwardRoute)),
                bind[SessionRepository].toInstance(mockSessionRepository)
              )
              .build()

          running(application) {

            val result = route(application, postRequest(cisExcuseEndDateKnownRouteCheckMode, "true")).value

            status(result) mustEqual SEE_OTHER
            redirectLocation(result).value mustEqual routes.ExcuseEndDateController.onPageLoad(Service.Cis, None, CheckMode).url
          }
        }

        "must redirect to send your appeal page when yes is submitted in CheckMode and a date has already been entered" in {
          val mockSessionRepository = mock[SessionRepository]

          when(mockSessionRepository.set(any())) thenReturn Future.successful(true)

          val application =
            applicationBuilder(userAnswers = Some(userAnswersWithDate))
              .overrides(
                bind[Navigator].toInstance(new FakeNavigator(onwardRoute)),
                bind[SessionRepository].toInstance(mockSessionRepository)
              )
              .build()

          running(application) {

            val result = route(application, postRequest(cisExcuseEndDateKnownRouteCheckMode, "true")).value

            status(result) mustEqual SEE_OTHER
            redirectLocation(result).value mustEqual onwardRoute.url
          }
        }

        "must redirect to send your appeal page when no is submitted in CheckMode" in {
          val mockSessionRepository = mock[SessionRepository]

          when(mockSessionRepository.set(any())) thenReturn Future.successful(true)

          val application =
            applicationBuilder(userAnswers = Some(userAnswersWithDate))
              .overrides(
                bind[Navigator].toInstance(new FakeNavigator(onwardRoute)),
                bind[SessionRepository].toInstance(mockSessionRepository)
              )
              .build()

          running(application) {

            val result = route(application, postRequest(cisExcuseEndDateKnownRouteCheckMode, "false")).value

            status(result) mustEqual SEE_OTHER
            redirectLocation(result).value mustEqual onwardRoute.url
          }
        }

        "must remove the previously entered excuse end date when no is submitted" in {
          val mockSessionRepository = mock[SessionRepository]

          when(mockSessionRepository.set(any())) thenReturn Future.successful(true)

          val application =
            applicationBuilder(userAnswers = Some(userAnswersWithDate))
              .overrides(
                bind[Navigator].toInstance(new FakeNavigator(onwardRoute)),
                bind[SessionRepository].toInstance(mockSessionRepository)
              )
              .build()

          running(application) {

            val result = route(application, postRequest(cisExcuseEndDateKnownRoute, "false")).value

            status(result) mustEqual SEE_OTHER

            val uaCaptor: ArgumentCaptor[UserAnswers] = ArgumentCaptor.forClass(classOf[UserAnswers])
            verify(mockSessionRepository).set(uaCaptor.capture())

            uaCaptor.getValue.get(ExcuseEndDateKnownPage).value mustEqual false
            uaCaptor.getValue.get(ExcuseEndDatePage) mustBe None
          }
        }

        "must keep the sid in the redirect when valid data is submitted and yes is chosen" in {

          val mockSessionRepository = mock[SessionRepository]

          when(mockSessionRepository.set(any())) thenReturn Future.successful(true)

          val application =
            applicationBuilder(userAnswers = Some(emptyUserAnswers))
              .overrides(bind[SessionRepository].toInstance(mockSessionRepository))
              .build()

          running(application) {
            val request = FakeRequest(POST, routes.ExcuseEndDateKnownController.onPageLoad(Service.Cis, Some("sid-1"), NormalMode).url)
                .withFormUrlEncodedBody(("value", "true"))

            val result = route(application, request).value

            status(result) mustEqual SEE_OTHER
            redirectLocation(result).value must include("sid=sid-1")
          }
        }

        "must keep the sid in the redirect when valid data is submitted and no is chosen" in {

          val mockSessionRepository = mock[SessionRepository]

          when(mockSessionRepository.set(any())) thenReturn Future.successful(true)

          val application =
            applicationBuilder(userAnswers = Some(emptyUserAnswers))
              .overrides(bind[SessionRepository].toInstance(mockSessionRepository))
              .build()

          running(application) {
            val request = FakeRequest(POST, routes.ExcuseEndDateKnownController.onPageLoad(Service.Cis, Some("sid-1"), NormalMode).url)
                .withFormUrlEncodedBody(("value", "false"))

            val result = route(application, request).value

            status(result) mustEqual SEE_OTHER
            redirectLocation(result).value mustEqual routes.AdditionalDetailsController.onPageLoad(Service.Cis, Some("sid-1"), NormalMode).url
          }
        }

        "must return a Bad Request and errors when invalid data is submitted" in {
          val application = applicationBuilder(userAnswers = Some(emptyUserAnswers)).build()

          val request =
            FakeRequest(POST, cisExcuseEndDateKnownRoute)
              .withFormUrlEncodedBody(("value", "invalid value"))

          running(application) {
            val boundForm = form.bind(Map("value" -> "invalid value"))

            val view = application.injector.instanceOf[ExcuseEndDateKnownView]

            val result = route(application, request).value

            status(result) mustEqual BAD_REQUEST
            contentAsString(result) mustEqual view(Service.Cis, boundForm, NormalMode)(request, messages(application)).toString
          }
        }

        "must redirect to Journey Recovery for a POST if no existing data is found" in {
          val application = applicationBuilder(userAnswers = None).build()

          running(application) {

            val result = route(application, postRequest(cisExcuseEndDateKnownRoute, "true")).value

            status(result) mustEqual SEE_OTHER
            redirectLocation(result).value mustEqual controllers.routes.JourneyRecoveryController.onPageLoad().url
          }
        }
      }
    }

    "when service is PAYE" - {

      ".onPageLoad" - {

        "must return OK and the correct view for a GET" in {
          val application = applicationBuilder(userAnswers = Some(emptyUserAnswers)).build()

          running(application) {
            val request = FakeRequest(GET, payeExcuseEndDateKnownRoute)

            val result = route(application, request).value

            val view = application.injector.instanceOf[ExcuseEndDateKnownView]

            status(result) mustEqual OK
            contentAsString(result) mustEqual view(Service.Paye, form, NormalMode)(request, messages(application)).toString
          }
        }

        "must populate the view correctly on a GET when the question has previously been answered" in {
          val userAnswers = emptyUserAnswers.set(ExcuseEndDateKnownPage, true).success.value

          val application = applicationBuilder(userAnswers = Some(userAnswers)).build()

          running(application) {
            val request = FakeRequest(GET, payeExcuseEndDateKnownRoute)

            val view = application.injector.instanceOf[ExcuseEndDateKnownView]

            val result = route(application, request).value

            status(result) mustEqual OK
            contentAsString(result) mustEqual view(Service.Paye, form.fill(true), NormalMode)(request, messages(application)).toString
          }
        }

        "must redirect to Journey Recovery for a GET if no existing data is found" in {
          val application = applicationBuilder(userAnswers = None).build()

          running(application) {
            val request = FakeRequest(GET, payeExcuseEndDateKnownRoute)

            val result = route(application, request).value

            status(result) mustEqual SEE_OTHER
            redirectLocation(result).value mustEqual controllers.routes.JourneyRecoveryController.onPageLoad().url
          }
        }
      }

      ".onSubmit" - {

        "must redirect to excuse end date page when yes is submitted in NormalMode" in {
          val mockSessionRepository = mock[SessionRepository]

          when(mockSessionRepository.set(any())) thenReturn Future.successful(true)

          val application =
            applicationBuilder(userAnswers = Some(emptyUserAnswers))
              .overrides(
                bind[Navigator].toInstance(new FakeNavigator(onwardRoute)),
                bind[SessionRepository].toInstance(mockSessionRepository)
              )
              .build()

          running(application) {

            val result = route(application, postRequest(payeExcuseEndDateKnownRoute, "true")).value

            status(result) mustEqual SEE_OTHER
            redirectLocation(result).value mustEqual onwardRoute.url
          }
        }

        "must redirect to additional details page when no is submitted in NormalMode" in {
          val mockSessionRepository = mock[SessionRepository]

          when(mockSessionRepository.set(any())) thenReturn Future.successful(true)

          val application =
            applicationBuilder(userAnswers = Some(emptyUserAnswers))
              .overrides(
                bind[Navigator].toInstance(new FakeNavigator(onwardRoute)),
                bind[SessionRepository].toInstance(mockSessionRepository)
              )
              .build()

          running(application) {

            val result = route(application, postRequest(payeExcuseEndDateKnownRoute, "false")).value

            status(result) mustEqual SEE_OTHER
            redirectLocation(result).value mustEqual routes.AdditionalDetailsController.onPageLoad(Service.Paye, None, NormalMode).url
          }
        }

        "must redirect to excuse end date page when yes is submitted in CheckMode and no date has been entered" in {
          val mockSessionRepository = mock[SessionRepository]

          when(mockSessionRepository.set(any())) thenReturn Future.successful(true)

          val application =
            applicationBuilder(userAnswers = Some(userAnswersAnsweredNo))
              .overrides(
                bind[Navigator].toInstance(new FakeNavigator(onwardRoute)),
                bind[SessionRepository].toInstance(mockSessionRepository)
              )
              .build()

          running(application) {

            val result = route(application, postRequest(payeExcuseEndDateKnownRouteCheckMode, "true")).value

            status(result) mustEqual SEE_OTHER
            redirectLocation(result).value mustEqual routes.ExcuseEndDateController.onPageLoad(Service.Paye, None, CheckMode).url
          }
        }

        "must redirect to send your appeal page when yes is submitted in CheckMode and a date has already been entered" in {
          val mockSessionRepository = mock[SessionRepository]

          when(mockSessionRepository.set(any())) thenReturn Future.successful(true)

          val application =
            applicationBuilder(userAnswers = Some(userAnswersWithDate))
              .overrides(
                bind[Navigator].toInstance(new FakeNavigator(onwardRoute)),
                bind[SessionRepository].toInstance(mockSessionRepository)
              )
              .build()

          running(application) {

            val result = route(application, postRequest(payeExcuseEndDateKnownRouteCheckMode, "true")).value

            status(result) mustEqual SEE_OTHER
            redirectLocation(result).value mustEqual onwardRoute.url
          }
        }

        "must redirect to send your appeal page when no is submitted in CheckMode" in {
          val mockSessionRepository = mock[SessionRepository]

          when(mockSessionRepository.set(any())) thenReturn Future.successful(true)

          val application =
            applicationBuilder(userAnswers = Some(userAnswersWithDate))
              .overrides(
                bind[Navigator].toInstance(new FakeNavigator(onwardRoute)),
                bind[SessionRepository].toInstance(mockSessionRepository)
              )
              .build()

          running(application) {

            val result = route(application, postRequest(payeExcuseEndDateKnownRouteCheckMode, "false")).value

            status(result) mustEqual SEE_OTHER
            redirectLocation(result).value mustEqual onwardRoute.url
          }
        }

        "must remove the previously entered excuse end date when no is submitted" in {
          val mockSessionRepository = mock[SessionRepository]

          when(mockSessionRepository.set(any())) thenReturn Future.successful(true)

          val application =
            applicationBuilder(userAnswers = Some(userAnswersWithDate))
              .overrides(
                bind[Navigator].toInstance(new FakeNavigator(onwardRoute)),
                bind[SessionRepository].toInstance(mockSessionRepository)
              )
              .build()

          running(application) {

            val result = route(application, postRequest(payeExcuseEndDateKnownRoute, "false")).value

            status(result) mustEqual SEE_OTHER

            val uaCaptor: ArgumentCaptor[UserAnswers] = ArgumentCaptor.forClass(classOf[UserAnswers])
            verify(mockSessionRepository).set(uaCaptor.capture())

            uaCaptor.getValue.get(ExcuseEndDateKnownPage).value mustEqual false
            uaCaptor.getValue.get(ExcuseEndDatePage) mustBe None
          }
        }

        "must return a Bad Request and errors when invalid data is submitted" in {
          val application = applicationBuilder(userAnswers = Some(emptyUserAnswers)).build()

          val request =
            FakeRequest(POST, payeExcuseEndDateKnownRoute)
              .withFormUrlEncodedBody(("value", "invalid value"))

          running(application) {
            val boundForm = form.bind(Map("value" -> "invalid value"))

            val view = application.injector.instanceOf[ExcuseEndDateKnownView]

            val result = route(application, request).value

            status(result) mustEqual BAD_REQUEST
            contentAsString(result) mustEqual view(Service.Paye, boundForm, NormalMode)(request, messages(application)).toString
          }
        }

        "must redirect to Journey Recovery for a POST if no existing data is found" in {
          val application = applicationBuilder(userAnswers = None).build()

          running(application) {

            val result = route(application, postRequest(payeExcuseEndDateKnownRoute, "true")).value

            status(result) mustEqual SEE_OTHER
            redirectLocation(result).value mustEqual controllers.routes.JourneyRecoveryController.onPageLoad().url
          }
        }
      }
    }
  }
}
