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
import controllers.routes
import models.{CheckMode, EmployerReference, GetAppealablePenaltyResponse, GetPenaltyAllowedResponse, SubmitAppealRequest, SubmitAppealResponse, WhyYouAreAppealing}
import org.jsoup.Jsoup
import org.mockito.ArgumentMatchers.any
import org.mockito.Mockito.{reset, times, verify, when}
import org.scalatest.BeforeAndAfterEach
import org.scalatestplus.mockito.MockitoSugar.mock
import pages.pas.*
import play.api.inject.bind
import play.api.test.FakeRequest
import play.api.test.Helpers.*
import play.twirl.api.TwirlHelperImports.twirlJavaCollectionToScala
import repositories.SessionRepository
import services.{CisAppealAPenaltyServiceGuard, CisPayePasService, SubmissionRequestError}
import uk.gov.hmrc.http.HeaderCarrier
import viewmodels.govuk.SummaryListFluency

import java.time.LocalDate
import scala.concurrent.Future

class SendYourAppealControllerSpec extends SpecBase with SummaryListFluency with BeforeAndAfterEach {

  private val mockService: CisPayePasService = mock[CisPayePasService]
  private val mockCisAppealAPenaltyServiceGuard: CisAppealAPenaltyServiceGuard = mock[CisAppealAPenaltyServiceGuard]

  private val getAppealablePenaltyResponse = GetAppealablePenaltyResponse(
    issueDate = LocalDate.of(2026, 1, 1),
    taxPeriodEndDate = LocalDate.of(2026, 4, 1),
    penaltyType = "CIS3",
    penaltyAmount = BigDecimal(100.00)
  )

  private val submitAppealRequest = SubmitAppealRequest(
    penaltyType = "CIS3",
    penaltyId = 1,
    additionalInformation = Some("Some details"),
    reasonCode = "20",
    excuseEndDate = Some(LocalDate.of(2023, 1, 1)),
    appellantType = "contractor"
  )

  private val submitCisAppealResponse = SubmitAppealResponse(
    acknowledgementReference = "58S41GNKDMEQDUZ",
    submissionTimestamp = "2011-05-13T15:53:36.496"
  )

  private lazy val sendYourAppealRoute = controllers.pas.routes.SendYourAppealController.onPageLoad(Service.Cis, None).url

  override def beforeEach(): Unit = {
    super.beforeEach()
    reset(mockService)
    reset(mockCisAppealAPenaltyServiceGuard)
  }

  "Send your appeal Controller" - {

    ".onPageLoad" - {

    "must return OK and the correct view for a GET" in {

      val userAnswers = emptyUserAnswers.copy(penaltyId = Some(1L))
        .set(WhyYouAreAppealingPage, WhyYouAreAppealing.Contractor).success.value

      val application = applicationBuilder(userAnswers = Some(userAnswers))
        .overrides(bind[CisPayePasService].toInstance(mockService))
        .build()

      when(mockService.getCisAppealablePenalty(any())(any[HeaderCarrier]))
        .thenReturn(Future.successful(getAppealablePenaltyResponse))

      running(application) {
        val request = FakeRequest(GET, controllers.pas.routes.SendYourAppealController.onPageLoad(Service.Cis, None).url)

        val result = route(application, request).value

        val doc = Jsoup.parse(contentAsString(result))
        val summaryKeys = doc.select(".govuk-summary-list__key").eachText()
        val summaryValues = doc.select(".govuk-summary-list__value").eachText()
        val summaries = summaryKeys.zip(summaryValues).toSeq

        status(result) mustEqual OK
        summaries must contain("Penalty ID", "1")
        summaries must contain("Penalty type", "Fixed penalty 1")
        summaries must contain("Issue date", "1 January 2026")
        summaries must contain("End of tax period", "1 April 2026")
        summaries must contain("Amount", "£100.00")
        summaries must contain("Reason for appeal", "I am a deemed contractor and didn’t use a subcontractor that month")
      }
    }

    "must redirect to missing answer page when required answer is missing" in {

      val userAnswers = emptyUserAnswers.copy(penaltyId = Some(1L))
        .set(WhyYouAreAppealingPage, WhyYouAreAppealing.NoneOfThese).success.value

      val application = applicationBuilder(userAnswers = Some(userAnswers))
        .overrides(bind[CisPayePasService].toInstance(mockService))
        .build()

      when(mockService.getCisAppealablePenalty(any())(any[HeaderCarrier]))
        .thenReturn(Future.successful(getAppealablePenaltyResponse))

      running(application) {
        val request = FakeRequest(GET, controllers.pas.routes.SendYourAppealController.onPageLoad(Service.Cis, None).url)

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual controllers.pas.routes.ExcuseEndDateKnownController.onPageLoad(Service.Cis, None, CheckMode).url
      }
    }

    "must redirect to JourneyRecovery when penaltyId is missing" in {

      val userAnswers = emptyUserAnswers
        .set(WhyYouAreAppealingPage, WhyYouAreAppealing.Contractor).success.value

      val application = applicationBuilder(userAnswers = Some(userAnswers))
        .overrides(bind[CisPayePasService].toInstance(mockService))
        .build()

      running(application) {
        val request = FakeRequest(GET, controllers.pas.routes.SendYourAppealController.onPageLoad(Service.Cis, None).url)

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual controllers.routes.JourneyRecoveryController.onPageLoad().url
      }
    }

    "must redirect to JourneyRecovery when service returns an error" in {

      val userAnswers = emptyUserAnswers.copy(penaltyId = Some(1L))
        .set(WhyYouAreAppealingPage, WhyYouAreAppealing.Contractor).success.value

      val application = applicationBuilder(userAnswers = Some(userAnswers))
        .overrides(bind[CisPayePasService].toInstance(mockService))
        .build()

      when(mockService.getCisAppealablePenalty(any())(any[HeaderCarrier]))
        .thenReturn(Future.failed(new RuntimeException("boom")))

      running(application) {
        val request = FakeRequest(GET, controllers.pas.routes.SendYourAppealController.onPageLoad(Service.Cis, None).url)

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual controllers.routes.JourneyRecoveryController.onPageLoad().url
        verify(mockService, times(1)).getCisAppealablePenalty(any())(any[HeaderCarrier])
      }
    }

    "must redirect to Journey Recovery for a GET if no existing data is found" in {

      val application = applicationBuilder(userAnswers = None).build()

      running(application) {
        val request = FakeRequest(GET, controllers.pas.routes.SendYourAppealController.onPageLoad(Service.Cis, None).url)

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual routes.JourneyRecoveryController.onPageLoad().url
      }
    }
  }

    ".onSubmit" - {

      "must redirect to appeal received page when valid data is submitted" in {
        val mockSessionRepository = mock[SessionRepository]

        when(mockSessionRepository.set(any())) thenReturn Future.successful(true)
        when(mockService.getCisAppealablePenalty(any())(any[HeaderCarrier]))
          .thenReturn(Future.successful(getAppealablePenaltyResponse))
        when(mockCisAppealAPenaltyServiceGuard.buildSubmissionRequest(any(), any(), any(), any(), any()))
          .thenReturn(Right(submitAppealRequest))
        when(mockService.getCisPenaltyAllowed(any())(any[HeaderCarrier]))
          .thenReturn(Future.successful(GetPenaltyAllowedResponse(true)))
        when(mockService.submitCisAppeal(any())(any[HeaderCarrier]))
          .thenReturn(Future.successful(submitCisAppealResponse))

        val application =
          applicationBuilder(userAnswers = Some(emptyUserAnswers.copy(penaltyId = Some(1L))))
            .overrides(
              bind[SessionRepository].toInstance(mockSessionRepository),
              bind[CisPayePasService].toInstance(mockService),
              bind[CisAppealAPenaltyServiceGuard].toInstance(mockCisAppealAPenaltyServiceGuard)
            )
            .build()

        running(application) {
          val request = FakeRequest(POST, sendYourAppealRoute)
          val result = route(application, request).value

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual controllers.pas.routes.CisAppealReceivedController.onPageLoad(Service.Cis, None).url // TODO: DTR-9789 - update to Appeal received page
        }
      }

      "must keep the sid when redirecting to the appeal received page" in {
        val mockSessionRepository = mock[SessionRepository]

        when(mockSessionRepository.set(any())) thenReturn Future.successful(true)
        when(mockService.getCisAppealablePenalty(any())(any[HeaderCarrier]))
          .thenReturn(Future.successful(getAppealablePenaltyResponse))
        when(mockCisAppealAPenaltyServiceGuard.buildSubmissionRequest(any(), any(), any(), any(), any()))
          .thenReturn(Right(submitAppealRequest))
        when(mockService.getCisPenaltyAllowed(any())(any[HeaderCarrier]))
          .thenReturn(Future.successful(GetPenaltyAllowedResponse(true)))
        when(mockService.submitCisAppeal(any())(any[HeaderCarrier]))
          .thenReturn(Future.successful(submitCisAppealResponse))

        val application =
          applicationBuilder(userAnswers = Some(emptyUserAnswers.copy(penaltyId = Some(1L))))
            .overrides(
              bind[SessionRepository].toInstance(mockSessionRepository),
              bind[CisPayePasService].toInstance(mockService),
              bind[CisAppealAPenaltyServiceGuard].toInstance(mockCisAppealAPenaltyServiceGuard)
            )
            .build()

        running(application) {
          val request = FakeRequest(POST, controllers.pas.routes.SendYourAppealController.onPageLoad(Service.Cis, Some("sid-1")).url)
          val result = route(application, request).value

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual controllers.pas.routes.CisAppealReceivedController.onPageLoad(Service.Cis, Some("sid-1")).url
        }
      }

      "must redirect to Journey Recovery when submit request fails to build" in {
        val mockSessionRepository = mock[SessionRepository]

        when(mockSessionRepository.set(any())) thenReturn Future.successful(true)
        when(mockService.getCisAppealablePenalty(any())(any[HeaderCarrier]))
          .thenReturn(Future.successful(getAppealablePenaltyResponse))
        when(mockCisAppealAPenaltyServiceGuard.buildSubmissionRequest(any(), any(), any(), any(), any()))
          .thenReturn(Left(SubmissionRequestError("Invalid data")))
        when(mockService.getCisPenaltyAllowed(any())(any[HeaderCarrier]))
          .thenReturn(Future.successful(GetPenaltyAllowedResponse(true)))


        val application =
          applicationBuilder(userAnswers = Some(emptyUserAnswers.copy(penaltyId = Some(1L))))
            .overrides(
              bind[SessionRepository].toInstance(mockSessionRepository),
              bind[CisPayePasService].toInstance(mockService),
              bind[CisAppealAPenaltyServiceGuard].toInstance(mockCisAppealAPenaltyServiceGuard)
            )
            .build()

        running(application) {
          val request = FakeRequest(POST, sendYourAppealRoute)
          val result = route(application, request).value

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual controllers.routes.JourneyRecoveryController.onPageLoad().url
        }
      }

      "must redirect to Journey Recovery when CIS penalty access is not allowed" in {
        val mockSessionRepository = mock[SessionRepository]

        when(mockSessionRepository.set(any())) thenReturn Future.successful(true)
        when(mockService.getCisAppealablePenalty(any())(any[HeaderCarrier]))
          .thenReturn(Future.successful(getAppealablePenaltyResponse))
        when(mockCisAppealAPenaltyServiceGuard.buildSubmissionRequest(any(), any(), any(), any(), any()))
          .thenReturn(Right(submitAppealRequest))
        when(mockService.getCisPenaltyAllowed(any())(any[HeaderCarrier]))
          .thenReturn(Future.successful(GetPenaltyAllowedResponse(false)))


        val application =
          applicationBuilder(userAnswers = Some(emptyUserAnswers.copy(penaltyId = Some(1L))))
            .overrides(
              bind[SessionRepository].toInstance(mockSessionRepository),
              bind[CisPayePasService].toInstance(mockService),
              bind[CisAppealAPenaltyServiceGuard].toInstance(mockCisAppealAPenaltyServiceGuard)
            )
            .build()

        running(application) {
          val request = FakeRequest(POST, sendYourAppealRoute)
          val result = route(application, request).value

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual controllers.routes.JourneyRecoveryController.onPageLoad().url
        }
      }

      "must redirect to Journey Recovery when penaltyId is missing" in {
        val mockSessionRepository = mock[SessionRepository]

        when(mockSessionRepository.set(any())) thenReturn Future.successful(true)
        when(mockService.getCisAppealablePenalty(any())(any[HeaderCarrier]))
          .thenReturn(Future.successful(getAppealablePenaltyResponse))
        when(mockCisAppealAPenaltyServiceGuard.buildSubmissionRequest(any(), any(), any(), any(), any()))
          .thenReturn(Right(submitAppealRequest))

        val application =
          applicationBuilder(userAnswers = Some(emptyUserAnswers.copy(penaltyId = None)))
            .overrides(
              bind[SessionRepository].toInstance(mockSessionRepository),
              bind[CisPayePasService].toInstance(mockService),
              bind[CisAppealAPenaltyServiceGuard].toInstance(mockCisAppealAPenaltyServiceGuard)
            )
            .build()

        running(application) {
          val request = FakeRequest(POST, sendYourAppealRoute)
          val result = route(application, request).value

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual controllers.routes.JourneyRecoveryController.onPageLoad().url
        }
      }

      "must redirect to Journey Recovery when CIS penalty allowed call fails" in {
        val mockSessionRepository = mock[SessionRepository]

        when(mockSessionRepository.set(any())) thenReturn Future.successful(true)
        when(mockService.getCisAppealablePenalty(any())(any[HeaderCarrier]))
          .thenReturn(Future.successful(getAppealablePenaltyResponse))
        when(mockCisAppealAPenaltyServiceGuard.buildSubmissionRequest(any(), any(), any(), any(), any()))
          .thenReturn(Right(submitAppealRequest))
        when(mockService.getCisPenaltyAllowed(any())(any[HeaderCarrier]))
          .thenReturn(Future.failed(new RuntimeException("Something went wrong")))

        val application =
          applicationBuilder(userAnswers = Some(emptyUserAnswers.copy(penaltyId = Some(1L))))
            .overrides(
              bind[SessionRepository].toInstance(mockSessionRepository),
              bind[CisPayePasService].toInstance(mockService),
              bind[CisAppealAPenaltyServiceGuard].toInstance(mockCisAppealAPenaltyServiceGuard)
            )
            .build()

        running(application) {
          val request = FakeRequest(POST, sendYourAppealRoute)
          val result = route(application, request).value

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual controllers.routes.JourneyRecoveryController.onPageLoad().url
        }
      }

      "must redirect to Journey Recovery when hmrcOfficeNumber is not numeric" in {
        val mockSessionRepository = mock[SessionRepository]

        val application =
          applicationBuilder(
            userAnswers = Some(emptyUserAnswers.copy(penaltyId = Some(1L))),
            employerReference = EmployerReference("ABC", "AB123")
          )
            .overrides(
              bind[SessionRepository].toInstance(mockSessionRepository),
              bind[CisPayePasService].toInstance(mockService),
              bind[CisAppealAPenaltyServiceGuard].toInstance(mockCisAppealAPenaltyServiceGuard)
            )
            .build()

        running(application) {
          val request = FakeRequest(POST, sendYourAppealRoute)
          val result = route(application, request).value

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual controllers.routes.JourneyRecoveryController.onPageLoad().url
          verify(mockService, times(0)).getCisPenaltyAllowed(any())(any[HeaderCarrier])
        }
      }

      "must redirect to Journey Recovery for a POST if no existing data is found" in {
        val application = applicationBuilder(userAnswers = None).build()

        running(application) {
          val request =
            FakeRequest(POST, sendYourAppealRoute)
          val result = route(application, request).value

          status(result) mustEqual SEE_OTHER
          redirectLocation(result).value mustEqual controllers.routes.JourneyRecoveryController.onPageLoad().url
        }
      }
    }
  }
}
