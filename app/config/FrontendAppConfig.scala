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

package config

import com.google.inject.{Inject, Singleton}
import models.WhyYouAreAppealing
import play.api.Configuration
import play.api.i18n.Lang
import play.api.mvc.RequestHeader
import models.Service

@Singleton
class FrontendAppConfig @Inject() (configuration: Configuration) {

  val host: String    = configuration.get[String]("host")
  val appName: String = configuration.get[String]("appName")

  private val contactHost = configuration.get[String]("contact-frontend.host")
  private val contactFormServiceIdentifier = "cis-paye-penalties-and-appeals-frontend"
  private lazy val cisOrgGenericNoticesPath: String = configuration.get[String]("urls.cisOrgGenericNotices")
  private lazy val noticeViewerBaseUrl: String =
    configuration.get[String]("microservice.services.notice-viewer.baseUrl")

  def feedbackUrl(implicit request: RequestHeader): String =
    s"$contactHost/contact/beta-feedback?service=$contactFormServiceIdentifier&backUrl=${host + request.uri}"

  val loginUrl: String         = configuration.get[String]("urls.login")
  val loginContinueUrl: String = configuration.get[String]("urls.loginContinue")

  /** The configured continue url ends with the old shared prefix, so swap that for the service root. */
  def loginContinueUrlFor(service: Service): String =
    loginContinueUrl.replace("/cis-paye-penalties-and-appeals", s"/${service.root}")

  /** Same idea for a path that isn't a service root, such as an old entry link. */
  def loginContinueUrlForPath(path: String): String =
    loginContinueUrl.replace("/cis-paye-penalties-and-appeals", path)

  val signOutUrl: String       = configuration.get[String]("urls.signOut")

  private val feedbackFrontend: String = configuration.get[String]("feedback-frontend.host")
  val exitSurveyUrl: String            = s"$feedbackFrontend/feedback/cis-paye-penalties-and-appeals-frontend"

  private val cisManageServiceBaseUrl: String = configuration.get[String]("cis-manage-frontend.host")
  val manageCisAccountOrgUrl: String = s"$cisManageServiceBaseUrl/construction-industry-scheme/management/org/manage-construction-industry-scheme-account"
  
  val reasonableExcusesUrl: String = configuration.get[String]("urls.reasonableExcuses")
  val latePaymentPenaltiesGuidanceUrl: String = configuration.get[String]("urls.latePaymentPenaltiesGuidance")
  val lateFilingPenaltiesGuidanceUrl: String = configuration.get[String]("urls.lateFilingPenaltiesGuidance")
  
  val languageTranslationEnabled: Boolean =
    configuration.get[Boolean]("features.welsh-translation")

  def languageMap: Map[String, Lang] = Map(
    "en" -> Lang("en"),
    "cy" -> Lang("cy")
  )

  def cisOrgGenericNoticesUrl(taxOfficeNumber: String, taxOfficeReference: String): String =
    s"$noticeViewerBaseUrl${cisOrgGenericNoticesPath.replace("{taxOfficeNumber}", taxOfficeNumber).replace("{taxOfficeReference}", taxOfficeReference)}"

  private def getReasons(key: String): Seq[WhyYouAreAppealing] = {
    val codes = configuration.get[String](key)
      .split(",")
      .map(_.trim)
      .filter(_.nonEmpty)
      .toSeq

    WhyYouAreAppealing.fromConfigCode(codes)
  }

  val cisReasons: Seq[WhyYouAreAppealing] = getReasons("pas.cis.late_filing_reason_codes")
  val payeFilingReasons: Seq[WhyYouAreAppealing] = getReasons("pas.paye.filing_appeal_reason_codes")
  val payePaymentReasons: Seq[WhyYouAreAppealing] = getReasons("pas.paye.payment_appeal_reason_codes")

  val timeout: Int   = configuration.get[Int]("timeout-dialog.timeout")
  val countdown: Int = configuration.get[Int]("timeout-dialog.countdown")

  val cacheTtl: Long = configuration.get[Int]("mongodb.timeToLiveInSeconds")

  // The splitter in front of the new service, remove after private beta
  val useRateLimitedAllowList: Boolean = configuration.get[Boolean]("features.use-rate-limited-allow-list")
  val splitterServiceName: String      = configuration.get[String]("splitter.service-name")
  val splitterAllowListName: String    = configuration.get[String]("splitter.allow-list-name")
  val legacyPasUrl: String             = configuration.get[String]("urls.legacyPas")
}
