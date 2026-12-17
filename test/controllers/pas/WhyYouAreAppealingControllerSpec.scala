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
import config.FrontendAppConfig
import forms.pas.WhyYouAreAppealingFormProvider
import models.{CheckMode, GetAppealablePenaltyRequest, GetAppealablePenaltyResponse, NormalMode, Service, UserAnswers, WhyYouAreAppealing}
import org.mockito.ArgumentCaptor
import org.mockito.ArgumentMatchers.any
import org.mockito.Mockito.{times, verify, when}
import org.scalatestplus.mockito.MockitoSugar
import pages.pas.*
import play.api.Application
import play.api.inject.bind
import play.api.mvc.AnyContentAsFormUrlEncoded
import play.api.test.FakeRequest
import play.api.test.Helpers.*
import repositories.SessionRepository
import services.CisPayePasService
import uk.gov.hmrc.http.HeaderCarrier
import views.html.pas.WhyYouAreAppealingView

import java.time.LocalDate
import scala.concurrent.Future

class WhyYouAreAppealingControllerSpec extends SpecBase with MockitoSugar {

  private lazy val whyYouAreAppealingRoute = routes.WhyYouAreAppealingController.onPageLoad(Service.Cis, None, NormalMode).url
  private lazy val whyYouAreAppealingCisRouteCheckMode = routes.WhyYouAreAppealingController.onPageLoad(Service.Cis, None, CheckMode).url
  private lazy val whyYouAreAppealingPayeRouteCheckMode = routes.WhyYouAreAppealingController.onPageLoad(Service.Paye, None, CheckMode).url
  private lazy val whyYouAreAppealingPayeRoute = routes.WhyYouAreAppealingController.onPageLoad(Service.Paye, None, NormalMode).url


  private val formProvider = new WhyYouAreAppealingFormProvider()
  private val form = formProvider()

  def postRequest(route: String, value: String): FakeRequest[AnyContentAsFormUrlEncoded] =
    FakeRequest(POST, route)
      .withFormUrlEncodedBody(("value", value))

  def applicationWithSessionRepository(mockSessionRepository: SessionRepository): Application =
    applicationBuilder(userAnswers = Some(emptyUserAnswers))
      .overrides(bind[SessionRepository].toInstance(mockSessionRepository))
      .build()

  private def payeApplication(
                               userAnswers: UserAnswers,
                               penaltyType: String,
                               mockSessionRepository: SessionRepository
                             ): Application = {

    val mockCisPayePasService = mock[CisPayePasService]

    val penaltyResponse = GetAppealablePenaltyResponse(
      issueDate = LocalDate.of(2026, 1, 1),
      taxPeriodEndDate = LocalDate.of(2026, 4, 5),
      penaltyType = penaltyType,
      penaltyAmount = BigDecimal("100.00")
    )

    when(
      mockCisPayePasService.getPayeAppealablePenalty(any())(any())
    ).thenReturn(Future.successful(penaltyResponse))

    applicationBuilder(userAnswers = Some(userAnswers))
      .overrides(
        bind[CisPayePasService].toInstance(mockCisPayePasService),
        bind[SessionRepository].toInstance(mockSessionRepository)
      )
      .build()
  }

  private def payeApplicationWithService(
                                          userAnswers: UserAnswers,
                                          mockCisPayePasService: CisPayePasService,
                                          mockSessionRepository: SessionRepository
                                        ): Application =
    applicationBuilder(userAnswers = Some(userAnswers))
      .overrides(
        bind[CisPayePasService].toInstance(mockCisPayePasService),
        bind[SessionRepository].toInstance(mockSessionRepository)
      )
      .build()

  private def mockSessionRepository(): SessionRepository = {
    val repository = mock[SessionRepository]
    when(repository.set(any())) thenReturn Future.successful(true)
    repository
  }

  "WhyYouAreAppealing Controller" - {

    "must return OK and the correct view for a GET" in {

      val application = applicationBuilder(userAnswers = Some(emptyUserAnswers)).build()

      running(application) {
        val request = FakeRequest(GET, whyYouAreAppealingRoute)

        val result = route(application, request).value

        val view = application.injector.instanceOf[WhyYouAreAppealingView]
        val appConfig = application.injector.instanceOf[FrontendAppConfig]

        status(result) mustEqual OK
        contentAsString(result) mustEqual view(Service.Cis, form, appConfig.cisReasons, NormalMode)(request, messages(application)).toString
      }
    }

    "must populate the view correctly on a GET when the question has previously been answered" in {

      val userAnswers = UserAnswers(userAnswersId).set(WhyYouAreAppealingPage, WhyYouAreAppealing.values.head).success.value

      val application = applicationBuilder(userAnswers = Some(userAnswers)).build()

      running(application) {
        val request = FakeRequest(GET, whyYouAreAppealingRoute)

        val view = application.injector.instanceOf[WhyYouAreAppealingView]
        val appConfig = application.injector.instanceOf[FrontendAppConfig]

        val result = route(application, request).value

        status(result) mustEqual OK
        contentAsString(result) mustEqual view(Service.Cis, form.fill(WhyYouAreAppealing.values.head), appConfig.cisReasons, NormalMode)(request, messages(application)).toString
      }
    }

    "must redirect to excuse end date page when valid data is submitted for an excuse end date reason in NormalMode" in {

      val mockSessionRepository = mock[SessionRepository]

      when(mockSessionRepository.set(any())) thenReturn Future.successful(true)

      val application = applicationWithSessionRepository(mockSessionRepository)

      running(application) {
        val result = route(application, postRequest(whyYouAreAppealingRoute, "3")).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual routes.ExcuseEndDateController.onPageLoad(Service.Cis, None, NormalMode).url
      }
    }

    "must keep the sid in the redirect when valid data is submitted" in {

      val mockSessionRepository = mock[SessionRepository]

      when(mockSessionRepository.set(any())) thenReturn Future.successful(true)

      val application = applicationWithSessionRepository(mockSessionRepository)

      running(application) {
        val result = route(application, postRequest(routes.WhyYouAreAppealingController.onPageLoad(Service.Cis, Some("sid-1"), NormalMode).url, "3")).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual routes.ExcuseEndDateController.onPageLoad(Service.Cis, Some("sid-1"), NormalMode).url
      }
    }

    "must redirect to excuse end date page when valid data is submitted for an excuse end date reason in CheckMode" in {

      val mockSessionRepository = mock[SessionRepository]

      when(mockSessionRepository.set(any())) thenReturn Future.successful(true)

      val application = applicationWithSessionRepository(mockSessionRepository)

      running(application) {
        val result = route(application, postRequest(whyYouAreAppealingCisRouteCheckMode, "3")).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual routes.ExcuseEndDateController.onPageLoad(Service.Cis, None, CheckMode).url
      }
    }

    "must redirect to excuse end date known page when valid data is submitted for reason 17" in {

      val mockSessionRepository = mock[SessionRepository]

      when(mockSessionRepository.set(any())) thenReturn Future.successful(true)

      val application = applicationWithSessionRepository(mockSessionRepository)

      running(application) {
        val result = route(application, postRequest(whyYouAreAppealingRoute, "17")).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual routes.ExcuseEndDateKnownController.onPageLoad(Service.Cis, None, NormalMode).url
      }
    }

    "must redirect to group 5 page (CisContractorEndDateController) when valid data is submitted for reason 20" in {

      val mockSessionRepository = mock[SessionRepository]

      when(mockSessionRepository.set(any())) thenReturn Future.successful(true)

      val application = applicationWithSessionRepository(mockSessionRepository)

      running(application) {
        val result = route(application, postRequest(whyYouAreAppealingRoute, "20")).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual routes.CisContractorEndDateController.onPageLoad(Service.Cis, None, NormalMode).url
      }
    }

    "must redirect to group 6 page (FileReturnDateController) when valid data is submitted for reason 5" in {

      val mockSessionRepository = mock[SessionRepository]

      when(mockSessionRepository.set(any())) thenReturn Future.successful(true)

      val application = applicationWithSessionRepository(mockSessionRepository)

      running(application) {
        val result = route(application, postRequest(whyYouAreAppealingRoute, "5")).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual routes.FileReturnDateController.onPageLoad(Service.Cis, None, NormalMode).url
      }
    }

    "must redirect to group 7 page (SendYourAppealController) when valid data is submitted for reason 18" in {

      val mockSessionRepository = mock[SessionRepository]

      when(mockSessionRepository.set(any())) thenReturn Future.successful(true)

      val application = applicationWithSessionRepository(mockSessionRepository)

      running(application) {
        val result = route(application, postRequest(whyYouAreAppealingRoute, "18")).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual routes.SendYourAppealController.onPageLoad(Service.Cis, None).url
      }
    }

    "must clear answers when WhyYouAreAppealing answer was previously another option than selected" in {

      val mockSessionRepository = mock[SessionRepository]

      when(mockSessionRepository.set(any())) thenReturn Future.successful(true)

      val userAnswers = UserAnswers(userAnswersId)
        .set(WhyYouAreAppealingPage, WhyYouAreAppealing.Victim).success.value
        .set(ExcuseEndDateKnownPage, true).success.value
        .set(ExcuseEndDatePage, LocalDate.of(2022, 10, 26)).success.value
        .set(CisContractorEndDatePage, LocalDate.of(2022, 10, 26)).success.value
        .set(FileReturnDatePage, LocalDate.of(2022, 10, 26)).success.value
        .set(AdditionalDetailsPage, "Some details").success.value

      val application = applicationBuilder(userAnswers = Some(userAnswers))
        .overrides(bind[SessionRepository].toInstance(mockSessionRepository))
        .build()

      running(application) {
        val result = route(application, postRequest(whyYouAreAppealingRoute, WhyYouAreAppealing.SeriousIllness.toString)).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual routes.ExcuseEndDateController.onPageLoad(Service.Cis, None, NormalMode).url
        val uaCaptor: ArgumentCaptor[UserAnswers] = ArgumentCaptor.forClass(classOf[UserAnswers])
        verify(mockSessionRepository).set(uaCaptor.capture())
        uaCaptor.getValue.get(ExcuseEndDateKnownPage).isDefined mustBe false
        uaCaptor.getValue.get(ExcuseEndDatePage).isDefined mustBe false
        uaCaptor.getValue.get(CisContractorEndDatePage).isDefined mustBe false
        uaCaptor.getValue.get(FileReturnDatePage).isDefined mustBe false
        uaCaptor.getValue.get(AdditionalDetailsPage).isDefined mustBe false
      }
    }

    "must not clear answers when WhyYouAreAppealing answer was previously the same option as selected" in {

      val mockSessionRepository = mock[SessionRepository]

      when(mockSessionRepository.set(any())) thenReturn Future.successful(true)

      val userAnswers = UserAnswers(userAnswersId)
        .set(WhyYouAreAppealingPage, WhyYouAreAppealing.Victim).success.value
        .set(ExcuseEndDateKnownPage, true).success.value
        .set(ExcuseEndDatePage, LocalDate.of(2022, 10, 26)).success.value
        .set(CisContractorEndDatePage, LocalDate.of(2022, 10, 26)).success.value
        .set(FileReturnDatePage, LocalDate.of(2022, 10, 26)).success.value
        .set(AdditionalDetailsPage, "Some details").success.value

      val application = applicationBuilder(userAnswers = Some(userAnswers))
        .overrides(bind[SessionRepository].toInstance(mockSessionRepository))
        .build()

      running(application) {
        val result = route(application, postRequest(whyYouAreAppealingRoute, WhyYouAreAppealing.Victim.toString)).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual routes.ExcuseEndDateController.onPageLoad(Service.Cis, None, NormalMode).url
        val uaCaptor: ArgumentCaptor[UserAnswers] = ArgumentCaptor.forClass(classOf[UserAnswers])
        verify(mockSessionRepository).set(uaCaptor.capture())
        uaCaptor.getValue.get(ExcuseEndDateKnownPage).isDefined mustBe true
        uaCaptor.getValue.get(ExcuseEndDatePage).isDefined mustBe true
        uaCaptor.getValue.get(CisContractorEndDatePage).isDefined mustBe true
        uaCaptor.getValue.get(FileReturnDatePage).isDefined mustBe true
        uaCaptor.getValue.get(AdditionalDetailsPage).isDefined mustBe true
      }
    }

    "must return a Bad Request and errors when invalid data is submitted" in {

      val application = applicationBuilder(userAnswers = Some(emptyUserAnswers)).build()

      running(application) {
        val request =
          FakeRequest(POST, whyYouAreAppealingRoute)
            .withFormUrlEncodedBody(("value", "invalid value"))

        val boundForm = form.bind(Map("value" -> "invalid value"))

        val view = application.injector.instanceOf[WhyYouAreAppealingView]
        val appConfig = application.injector.instanceOf[FrontendAppConfig]

        val result = route(application, request).value

        status(result) mustEqual BAD_REQUEST
        contentAsString(result) mustEqual view(Service.Cis, boundForm, appConfig.cisReasons, NormalMode)(request, messages(application)).toString
      }
    }

    "must redirect to Journey Recovery for a GET if no existing data is found" in {

      val application = applicationBuilder(userAnswers = None).build()

      running(application) {
        val request = FakeRequest(GET, whyYouAreAppealingRoute)

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual controllers.routes.JourneyRecoveryController.onPageLoad().url
      }
    }

    "redirect to Journey Recovery for a POST if no existing data is found" in {

      val application = applicationBuilder(userAnswers = None).build()

      running(application) {
        val result = route(application, postRequest(whyYouAreAppealingRoute, WhyYouAreAppealing.values.head.toString)).value

        status(result) mustEqual SEE_OTHER

        redirectLocation(result).value mustEqual controllers.routes.JourneyRecoveryController.onPageLoad().url
      }
    }

    "must return OK and the filing appeal reasons for a PAYE filing penalty" in {

      val userAnswers = UserAnswers(
        userAnswersId,
        penaltyId = Some(123L)
      )

      val application = payeApplication(userAnswers, "F", mockSessionRepository())

      running(application) {
        val request = FakeRequest(GET, whyYouAreAppealingPayeRoute)
        val result = route(application, request).value

        val view = application.injector.instanceOf[WhyYouAreAppealingView]
        val appConfig = application.injector.instanceOf[FrontendAppConfig]

        status(result) mustEqual OK
        contentAsString(result) mustEqual
          view(
            Service.Paye,
            form,
            appConfig.payeFilingReasons,
            NormalMode
          )(request, messages(application)).toString
      }
    }

    "must return OK and the payment appeal reasons for a PAYE payment penalty" in {

      val userAnswers = UserAnswers(
        userAnswersId,
        penaltyId = Some(123L)
      )

      val application = payeApplication(userAnswers, "P", mockSessionRepository())

      running(application) {
        val request = FakeRequest(GET, whyYouAreAppealingPayeRoute)
        val result = route(application, request).value

        val view = application.injector.instanceOf[WhyYouAreAppealingView]
        val appConfig = application.injector.instanceOf[FrontendAppConfig]

        status(result) mustEqual OK
        contentAsString(result) mustEqual
          view(
            Service.Paye,
            form,
            appConfig.payePaymentReasons,
            NormalMode
          )(request, messages(application)).toString
      }
    }

    "must redirect to journey recovery when the PAYE penalty ID is missing" in {

      val application = payeApplication(emptyUserAnswers, "F", mockSessionRepository())

      running(application) {
        val request = FakeRequest(GET, whyYouAreAppealingPayeRoute)
        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual
          controllers.routes.JourneyRecoveryController.onPageLoad().url
      }
    }

    "must redirect to journey recovery when the PAYE penalty type is unsupported" in {

      val userAnswers = UserAnswers(
        userAnswersId,
        penaltyId = Some(123L)
      )

      val application = payeApplication(userAnswers, "X", mockSessionRepository())

      running(application) {
        val request = FakeRequest(GET, whyYouAreAppealingPayeRoute)
        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual
          controllers.routes.JourneyRecoveryController.onPageLoad().url
      }
    }

    "must return a Bad Request and the filing appeal reasons when invalid data is submitted for a PAYE filing penalty" in {

      val userAnswers = UserAnswers(
        userAnswersId,
        penaltyId = Some(123L)
      )

      val application = payeApplication(userAnswers, "F", mockSessionRepository())

      running(application) {
        val request =
          FakeRequest(POST, whyYouAreAppealingPayeRoute)
            .withFormUrlEncodedBody(("value", "invalid value"))

        val boundForm = form.bind(Map("value" -> "invalid value"))

        val view = application.injector.instanceOf[WhyYouAreAppealingView]
        val appConfig = application.injector.instanceOf[FrontendAppConfig]

        val result = route(application, request).value

        status(result) mustEqual BAD_REQUEST
        contentAsString(result) mustEqual
          view(
            Service.Paye,
            boundForm,
            appConfig.payeFilingReasons,
            NormalMode
          )(request, messages(application)).toString
      }
    }

    "must redirect to PAYE-7 (AdditionalDetailsController) for a reason in PAYE excuse group 1" in {

      val userAnswers = UserAnswers(
        userAnswersId,
        penaltyId = Some(123L)
      )

      val application = payeApplication(userAnswers, "F", mockSessionRepository())

      running(application) {
        val result = route(application, postRequest(whyYouAreAppealingPayeRoute, "2")).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual
          routes.AdditionalDetailsController.onPageLoad(Service.Paye, None, NormalMode).url
      }
    }

    "must redirect to PAYE-4 (ExcuseEndDateController) for a reason in PAYE excuse group 2" in {

      val userAnswers = UserAnswers(
        userAnswersId,
        penaltyId = Some(123L)
      )

      val application = payeApplication(userAnswers, "F", mockSessionRepository())

      running(application) {
        val result = route(application, postRequest(whyYouAreAppealingPayeRoute, "3")).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual
          routes.ExcuseEndDateController.onPageLoad(Service.Paye, None, NormalMode).url
      }
    }

    "must redirect to PAYE-4a (ExcuseEndDateKnownController) for reason 17 in the shared excuse group 3" in {

      val userAnswers = UserAnswers(
        userAnswersId,
        penaltyId = Some(123L)
      )

      val application = payeApplication(userAnswers, "F", mockSessionRepository())

      running(application) {
        val result = route(application, postRequest(whyYouAreAppealingPayeRoute, "17")).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual
          routes.ExcuseEndDateKnownController.onPageLoad(Service.Paye, None, NormalMode).url
      }
    }

    "must redirect to PAYE-5 (EmployingStopDateController) for a reason in PAYE excuse group 4" in {

      val userAnswers = UserAnswers(
        userAnswersId,
        penaltyId = Some(123L)
      )

      val application = payeApplication(userAnswers, "F", mockSessionRepository())

      running(application) {
        val result = route(application, postRequest(whyYouAreAppealingPayeRoute, "1")).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual
          routes.EmployingStopDateController.onPageLoad(None, NormalMode).url
      }
    }

    "must redirect to PAYE-7 (AdditionalDetailsController) for a payment penalty reason in PAYE excuse group 1" in {
      val userAnswers = UserAnswers(userAnswersId, penaltyId = Some(123L))
      val application = payeApplication(userAnswers, "P", mockSessionRepository())

      running(application) {
        val result = route(application, postRequest(whyYouAreAppealingPayeRoute, "14")).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual
          routes.AdditionalDetailsController.onPageLoad(Service.Paye, None, NormalMode).url
      }
    }

    "must reject a payment-only reason when submitting a filing penalty appeal" in {
      val userAnswers = UserAnswers(userAnswersId, penaltyId = Some(123L))
      val application = payeApplication(userAnswers, "F", mockSessionRepository())

      running(application) {
        val result = route(application, postRequest(whyYouAreAppealingPayeRoute, "14")).value

        status(result) mustEqual BAD_REQUEST
      }
    }

    "must reject a filing-only reason when submitting a payment penalty appeal" in {
      val userAnswers = UserAnswers(userAnswersId, penaltyId = Some(123L))
      val application = payeApplication(userAnswers, "P", mockSessionRepository())

      running(application) {
        val result = route(application, postRequest(whyYouAreAppealingPayeRoute, "4")).value

        status(result) mustEqual BAD_REQUEST
      }
    }

    "must return OK and the filing appeal reasons in CheckMode for a PAYE filing penalty" in {

      val userAnswers = UserAnswers(userAnswersId, penaltyId = Some(123L))
        .set(WhyYouAreAppealingPage, WhyYouAreAppealing.FilingExpectationIncorrect).success.value

      val application = payeApplication(userAnswers, "F", mockSessionRepository())

      running(application) {
        val request = FakeRequest(GET, whyYouAreAppealingPayeRouteCheckMode)
        val result = route(application, request).value

        val view = application.injector.instanceOf[WhyYouAreAppealingView]
        val appConfig = application.injector.instanceOf[FrontendAppConfig]

        status(result) mustEqual OK
        contentAsString(result) mustEqual
          view(
            Service.Paye,
            form.fill(WhyYouAreAppealing.FilingExpectationIncorrect),
            appConfig.payeFilingReasons,
            CheckMode
          )(request, messages(application)).toString
      }
    }

    "must redirect to PAYE-7 in CheckMode when a valid group 1 reason is submitted" in {

      val userAnswers = UserAnswers(userAnswersId, penaltyId = Some(123L))
      val application = payeApplication(userAnswers, "F", mockSessionRepository())

      running(application) {
        val result = route(
          application,
          postRequest(whyYouAreAppealingPayeRouteCheckMode, "2")
        ).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual
          routes.AdditionalDetailsController.onPageLoad(Service.Paye, None, CheckMode).url
      }
    }

    "must clear answers when WhyYouAreAppealing answer was previously another option than selected for PAYE" in {

      val mockRepository = mockSessionRepository()

      val userAnswers = UserAnswers(userAnswersId, penaltyId = Some(123L))
        .set(WhyYouAreAppealingPage, WhyYouAreAppealing.Victim).success.value
        .set(ExcuseEndDateKnownPage, true).success.value
        .set(ExcuseEndDatePage, LocalDate.of(2022, 10, 26)).success.value
        .set(CisContractorEndDatePage, LocalDate.of(2022, 10, 26)).success.value
        .set(FileReturnDatePage, LocalDate.of(2022, 10, 26)).success.value
        .set(AdditionalDetailsPage, "Some details").success.value

      val application = payeApplication(userAnswers, "F", mockRepository)

      running(application) {
        val result = route(
          application,
          postRequest(whyYouAreAppealingPayeRoute, WhyYouAreAppealing.SeriousIllness.toString)
        ).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual
          routes.ExcuseEndDateController.onPageLoad(Service.Paye, None, NormalMode).url

        val uaCaptor: ArgumentCaptor[UserAnswers] =
          ArgumentCaptor.forClass(classOf[UserAnswers])

        verify(mockRepository).set(uaCaptor.capture())

        uaCaptor.getValue.get(ExcuseEndDateKnownPage).isDefined mustBe false
        uaCaptor.getValue.get(ExcuseEndDatePage).isDefined mustBe false
        uaCaptor.getValue.get(CisContractorEndDatePage).isDefined mustBe false
        uaCaptor.getValue.get(FileReturnDatePage).isDefined mustBe false
        uaCaptor.getValue.get(AdditionalDetailsPage).isDefined mustBe false
      }
    }

    "must not clear answers when WhyYouAreAppealing answer was previously the same option as selected for PAYE" in {

      val mockRepository = mockSessionRepository()

      val userAnswers = UserAnswers(userAnswersId, penaltyId = Some(123L))
        .set(WhyYouAreAppealingPage, WhyYouAreAppealing.Victim).success.value
        .set(ExcuseEndDateKnownPage, true).success.value
        .set(ExcuseEndDatePage, LocalDate.of(2022, 10, 26)).success.value
        .set(CisContractorEndDatePage, LocalDate.of(2022, 10, 26)).success.value
        .set(FileReturnDatePage, LocalDate.of(2022, 10, 26)).success.value
        .set(AdditionalDetailsPage, "Some details").success.value

      val application = payeApplication(userAnswers, "F", mockRepository)

      running(application) {
        val result = route(
          application,
          postRequest(whyYouAreAppealingPayeRoute, WhyYouAreAppealing.Victim.toString)
        ).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual
          routes.ExcuseEndDateController.onPageLoad(Service.Paye, None, NormalMode).url

        val uaCaptor: ArgumentCaptor[UserAnswers] =
          ArgumentCaptor.forClass(classOf[UserAnswers])

        verify(mockRepository).set(uaCaptor.capture())

        uaCaptor.getValue.get(ExcuseEndDateKnownPage).isDefined mustBe true
        uaCaptor.getValue.get(ExcuseEndDatePage).isDefined mustBe true
        uaCaptor.getValue.get(CisContractorEndDatePage).isDefined mustBe true
        uaCaptor.getValue.get(FileReturnDatePage).isDefined mustBe true
        uaCaptor.getValue.get(AdditionalDetailsPage).isDefined mustBe true
      }
    }

    "must send the correct penalty details to the backend for a PAYE penalty" in {

      val mockCisPayePasService = mock[CisPayePasService]
      val mockRepository = mockSessionRepository()

      val penaltyResponse = GetAppealablePenaltyResponse(
        issueDate = LocalDate.of(2026, 1, 1),
        taxPeriodEndDate = LocalDate.of(2026, 4, 5),
        penaltyType = "F",
        penaltyAmount = BigDecimal("100.00")
      )

      when(
        mockCisPayePasService.getPayeAppealablePenalty(any())(any())
      ).thenReturn(Future.successful(penaltyResponse))

      val userAnswers = UserAnswers(
        userAnswersId,
        penaltyId = Some(123L)
      )

      val application = payeApplicationWithService(
        userAnswers,
        mockCisPayePasService,
        mockRepository
      )

      running(application) {
        val request = FakeRequest(GET, whyYouAreAppealingPayeRoute)
        val result = route(application, request).value

        status(result) mustEqual OK

        val requestCaptor: ArgumentCaptor[GetAppealablePenaltyRequest] =
          ArgumentCaptor.forClass(classOf[GetAppealablePenaltyRequest])

        verify(mockCisPayePasService).getPayeAppealablePenalty(requestCaptor.capture())(any())

        requestCaptor.getValue mustEqual GetAppealablePenaltyRequest(
          penaltyId = 123L,
          hmrcOfficeNumber = "100",
          schemeReferenceNumber = "AB123"
        )
      }
    }

    "must redirect to JourneyRecovery when the service call fails on GET" in {

      val userAnswers = emptyUserAnswers.copy(penaltyId = Some(1L))
      val mockService = mock[CisPayePasService]

      when(mockService.getPayeAppealablePenalty(any())(any[HeaderCarrier]))
        .thenReturn(Future.failed(new RuntimeException("boom")))

      val application = payeApplicationWithService(
        userAnswers,
        mockService,
        mockSessionRepository()
      )

      running(application) {
        val request = FakeRequest(
          GET,
          controllers.pas.routes.WhyYouAreAppealingController.onPageLoad(Service.Paye, None, NormalMode).url
        )

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual
          controllers.routes.JourneyRecoveryController.onPageLoad().url

        verify(mockService, times(1)).getPayeAppealablePenalty(any())(any[HeaderCarrier])
      }
    }

    "must redirect to JourneyRecovery when service returns an error on POST" in {

      val userAnswers = emptyUserAnswers.copy(penaltyId = Some(1L))

      val mockService = mock[CisPayePasService]
      val mockRepository = mockSessionRepository()

      when(mockService.getPayeAppealablePenalty(any())(any[HeaderCarrier]))
        .thenReturn(Future.failed(new RuntimeException("boom")))

      val application = payeApplicationWithService(
        userAnswers,
        mockService,
        mockRepository
      )

      running(application) {
        val result = route(
          application,
          postRequest(whyYouAreAppealingPayeRoute, "3")
        ).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual controllers.routes.JourneyRecoveryController.onPageLoad().url

        verify(mockService, times(1)).getPayeAppealablePenalty(any())(any[HeaderCarrier])
      }
    }

    "must redirect to JourneyRecovery when penaltyId is missing on GET" in {

      val application = payeApplication(
        emptyUserAnswers,
        "F",
        mockSessionRepository()
      )

      running(application) {
        val request = FakeRequest(
          GET,
          controllers.pas.routes.WhyYouAreAppealingController
            .onPageLoad(Service.Paye, None, NormalMode).url
        )

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual controllers.routes.JourneyRecoveryController.onPageLoad().url
      }
    }

    "must redirect to JourneyRecovery when penaltyId is missing on POST" in {

      val application = payeApplication(
        emptyUserAnswers,
        "F",
        mockSessionRepository()
      )

      running(application) {
        val result = route(
          application,
          postRequest(whyYouAreAppealingPayeRoute, "3")
        ).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual controllers.routes.JourneyRecoveryController.onPageLoad().url
      }
    }

    "must redirect to JourneyRecovery when saving user answers fails on POST" in {

      val userAnswers = emptyUserAnswers.copy(penaltyId = Some(123L))
      val mockRepository = mock[SessionRepository]

      when(mockRepository.set(any()))
        .thenReturn(Future.failed(new RuntimeException("boom")))

      val application = payeApplication(userAnswers, "P", mockRepository)

      running(application) {
        val result = route(
          application,
          postRequest(whyYouAreAppealingPayeRoute, WhyYouAreAppealing.SeriousIllness.toString)
        ).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual
          controllers.routes.JourneyRecoveryController.onPageLoad().url

        verify(mockRepository, times(1)).set(any())
      }
    }
  }
}
