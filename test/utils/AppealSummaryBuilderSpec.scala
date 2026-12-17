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

package utils

import base.SpecBase
import services.CisPayePasService
import controllers.routes
import models.*
import models.requests.DataRequest
import org.mockito.ArgumentMatchers.{any, eq as eqTo}
import org.mockito.Mockito.*
import org.scalatest.EitherValues.convertLeftProjectionToValuable
import org.scalatestplus.mockito.MockitoSugar
import pages.pas.*
import play.api.i18n.Messages
import play.api.mvc.{AnyContentAsEmpty, Result}
import play.api.mvc.Results.Redirect
import play.api.test.FakeRequest
import play.api.test.Helpers.*
import uk.gov.hmrc.govukfrontend.views.viewmodels.summarylist.{SummaryList, SummaryListRow}
import uk.gov.hmrc.http.HeaderCarrier
import viewmodels.appealablePenalties.PenaltyDetailsViewModel
import viewmodels.checkAnswers.*
import viewmodels.govuk.summarylist.*
import viewmodels.checkAnswers.summary.SummaryRowResult.Row

import java.time.LocalDate
import scala.concurrent.ExecutionContext.Implicits.global
import scala.concurrent.Future

class AppealSummaryBuilderSpec extends SpecBase with MockitoSugar {

  "AppealSummaryBuilder" - {

    "when penaltyId is missing from UserAnswers" - {

      "must redirect to JourneyRecoveryController and never call CisPayePasService" in new Fixture {
        implicit val request: DataRequest[AnyContentAsEmpty.type] =
          dataRequest(emptyUserAnswers.copy(penaltyId = None))

        val result: Either[Result, AppealSummaries] = builder.build(Service.Cis, submitted = true).futureValue

        result mustEqual Left(Redirect(routes.JourneyRecoveryController.onPageLoad()))
        verify(mockCisPayePasService, never()).getCisAppealablePenalty(any())(any[HeaderCarrier])
      }
    }

    "when submitted is true" - {

      "must return Right(AppealSummaries) with row actions stripped when all required rows are present" in new Fixture {
        implicit val request: DataRequest[AnyContentAsEmpty.type] = dataRequest(completeUserAnswers)

        when(mockCisPayePasService.getCisAppealablePenalty(eqTo(expectedServiceRequest))(any[HeaderCarrier]))
          .thenReturn(Future.successful(serviceResponse))

        val result: Either[Result, AppealSummaries] = builder.build(Service.Cis, submitted = true).futureValue

        result mustBe Right(
          AppealSummaries(
            penaltyDetailsSummaryList = expectedPenaltyDetailsSummaryList,
            answersSummaryList = SummaryListViewModel(
              Seq(
                Some(WhyYouAreAppealingSummary.row(Service.Cis, None, completeUserAnswers)),
                ExcuseEndDateKnownSummary.row(Service.Cis, None, completeUserAnswers),
                ExcuseEndDateSummary.row(Service.Cis, None, completeUserAnswers),
                CisContractorEndDateSummary.row(Service.Cis, None, completeUserAnswers),
                FileReturnDateSummary.row(Service.Cis, None, completeUserAnswers),
                AdditionalDetailsSummary.row(Service.Cis, None, completeUserAnswers)
              ).flatten.collect { case Row(r) => r.copy(actions = None) }
            )
          )
        )

        result.toOption.value.answersSummaryList.rows.forall(_.actions.isEmpty) mustBe true
        verify(mockCisPayePasService, times(1)).getCisAppealablePenalty(eqTo(expectedServiceRequest))(any[HeaderCarrier])
      }

      "must redirect to JourneyRecoveryController and never call CisPayePasService when any row is missing" in new Fixture {
        implicit val request: DataRequest[AnyContentAsEmpty.type] = dataRequest(incompleteUserAnswers)

        val result: Either[Result, AppealSummaries] = builder.build(Service.Cis, submitted = true).futureValue

        result mustEqual Left(Redirect(routes.JourneyRecoveryController.onPageLoad()))
        verify(mockCisPayePasService, never()).getCisAppealablePenalty(any())(any[HeaderCarrier])
      }
    }

    "when submitted is false" - {

      "must return Right(AppealSummaries) with row actions preserved when all required rows are present" in new Fixture {
        implicit val request: DataRequest[AnyContentAsEmpty.type] = dataRequest(completeUserAnswers)

        when(mockCisPayePasService.getCisAppealablePenalty(eqTo(expectedServiceRequest))(any[HeaderCarrier]))
          .thenReturn(Future.successful(serviceResponse))

        val result: Either[Result, AppealSummaries] = builder.build(Service.Cis, submitted = false).futureValue

        val expectedRows: Seq[SummaryListRow] = Seq(
          Some(WhyYouAreAppealingSummary.row(Service.Cis, None, completeUserAnswers)),
          ExcuseEndDateKnownSummary.row(Service.Cis, None, completeUserAnswers),
          ExcuseEndDateSummary.row(Service.Cis, None, completeUserAnswers),
          CisContractorEndDateSummary.row(Service.Cis, None, completeUserAnswers),
          FileReturnDateSummary.row(Service.Cis, None, completeUserAnswers),
          AdditionalDetailsSummary.row(Service.Cis, None, completeUserAnswers)
        ).flatten.collect { case Row(r) => r }

        result mustBe Right(
          AppealSummaries(
            penaltyDetailsSummaryList = expectedPenaltyDetailsSummaryList,
            answersSummaryList = SummaryListViewModel(expectedRows)
          )
        )

        result.toOption.value.answersSummaryList.rows.exists(_.actions.isDefined) mustBe true
        verify(mockCisPayePasService, times(1)).getCisAppealablePenalty(eqTo(expectedServiceRequest))(any[HeaderCarrier])
      }

      "must redirect to the Call returned by redirectOrRender and never call CisPayePasService when a row is missing" in new Fixture {
        implicit val request: DataRequest[AnyContentAsEmpty.type] = dataRequest(incompleteUserAnswers)

        val result: Either[Result, AppealSummaries] = builder.build(Service.Cis, submitted = false).futureValue

        result.isLeft mustBe true
        result.left.value.header.status mustEqual SEE_OTHER
        verify(mockCisPayePasService, never()).getCisAppealablePenalty(any())(any[HeaderCarrier])
      }
    }

    "when CisPayePasService fails" - {

      "must propagate the failed Future" in new Fixture {
        implicit val request: DataRequest[AnyContentAsEmpty.type] = dataRequest(completeUserAnswers)

        when(mockCisPayePasService.getCisAppealablePenalty(eqTo(expectedServiceRequest))(any[HeaderCarrier]))
          .thenReturn(Future.failed(new RuntimeException("Service error")))

        val ex: Throwable = builder.build(Service.Cis, submitted = true).failed.futureValue
        ex.getMessage mustEqual "Service error"
      }
    }
    
    "when service is PAYE" - {
      "must call getPayeAppealablePenalty and return Right(AppealSummaries)" in new Fixture {
        implicit val request: DataRequest[AnyContentAsEmpty.type] = dataRequest(completeUserAnswers)

        when(mockCisPayePasService.getPayeAppealablePenalty(eqTo(expectedServiceRequest))(any[HeaderCarrier]))
          .thenReturn(Future.successful(serviceResponse))

        val result: Either[Result, AppealSummaries] = builder.build(Service.Paye, submitted = true).futureValue

        result.isRight mustBe true

        verify(mockCisPayePasService, times(1)).getPayeAppealablePenalty(eqTo(expectedServiceRequest))(any[HeaderCarrier])
        verify(mockCisPayePasService, never()).getCisAppealablePenalty(any())(any[HeaderCarrier])
      }
    }

  }

  trait Fixture {
    implicit val hc: HeaderCarrier = HeaderCarrier()
    implicit val messages: Messages = stubMessages()

    val mockCisPayePasService: CisPayePasService = mock[CisPayePasService]
    val builder = new AppealSummaryBuilder(mockCisPayePasService)

    val testPenaltyId: Long = 100003L
    val testEmployerRef: EmployerReference = EmployerReference("123", "AB456")

    val expectedServiceRequest: GetAppealablePenaltyRequest = GetAppealablePenaltyRequest(
      penaltyId = testPenaltyId,
      hmrcOfficeNumber = testEmployerRef.hmrcOfficeNumber,
      schemeReferenceNumber = testEmployerRef.schemeReferenceNumber
    )

    val serviceResponse: GetAppealablePenaltyResponse = GetAppealablePenaltyResponse(
      issueDate = LocalDate.of(2026, 10, 25),
      taxPeriodEndDate = LocalDate.of(2027, 4, 1),
      penaltyType = "CIS3",
      penaltyAmount = BigDecimal(996.23)
    )

    val expectedPenaltyDetailsSummaryList: SummaryList = PenaltyDetailsSummaryList(
      PenaltyDetailsViewModel.from(
        GetAppealablePenaltyItem(
          penaltyId = testPenaltyId,
          issueDate = serviceResponse.issueDate,
          taxPeriodEndDate = serviceResponse.taxPeriodEndDate,
          penaltyType = serviceResponse.penaltyType,
          penaltyAmount = serviceResponse.penaltyAmount
        )
      )
    )

    val completeUserAnswers: UserAnswers = emptyUserAnswers
      .copy(penaltyId = Some(testPenaltyId))
      .set(WhyYouAreAppealingPage, WhyYouAreAppealing.SeriousIllness).success.value
      .set(ExcuseEndDatePage, LocalDate.of(2025, 1, 1)).success.value
      .set(AdditionalDetailsPage, "dog ate homework").success.value

    val incompleteUserAnswers: UserAnswers = emptyUserAnswers
      .copy(penaltyId = Some(testPenaltyId))

    def dataRequest(userAnswers: UserAnswers): DataRequest[AnyContentAsEmpty.type] =
      DataRequest(
        request = FakeRequest(),
        userId = "user-id",
        employerReference = testEmployerRef,
        userAnswers = userAnswers
      )
  }
}
