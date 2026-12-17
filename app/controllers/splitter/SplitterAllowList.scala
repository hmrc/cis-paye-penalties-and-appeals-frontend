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

package controllers.splitter

import config.FrontendAppConfig
import connectors.RateLimitedAllowListConnector
import models.requests.SplitterRequest
import play.api.Logging
import uk.gov.hmrc.http.HeaderCarrier

import scala.concurrent.{ExecutionContext, Future}
import scala.util.control.NonFatal

trait SplitterAllowList extends Logging {

  protected def config: FrontendAppConfig
  protected def rateLimitedAllowListConnector: RateLimitedAllowListConnector

  /** False when the allow list is switched off or the user has no identifier. If the allow list can't be reached the user
    * stays on the legacy service, so a problem there never takes the new service's users down with it.
    */
  protected def checkAllowList[A](request: SplitterRequest[A])(implicit hc: HeaderCarrier, ec: ExecutionContext): Future[Boolean] =
    if (config.useRateLimitedAllowList) {
      request.identifier match {
        case Some(identifier) =>
          rateLimitedAllowListConnector
            .checkAllowList(config.splitterServiceName, config.splitterAllowListName, identifier)
            .recover {
              case NonFatal(e) =>
                logger.error(s"[SplitterAllowList][checkAllowList] Allow list check failed, sending the user to legacy: ${e.getMessage}", e)
                false
            }
        case None =>
          Future.successful(false)
      }
    } else Future.successful(false)
}
