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

package services

import connectors.CisPayePasConnector
import models.*
import play.api.Logging
import uk.gov.hmrc.http.HeaderCarrier

import javax.inject.Inject
import scala.concurrent.Future

class ClientListService @Inject()(backendConnector: CisPayePasConnector) extends Logging {
  
  def getClientListDownloadStatus(clientListStatusRequest: ClientListStatusRequest)
                     (implicit hc: HeaderCarrier): Future[ClientListStatusResponse] = {
    logger.debug("[ClientListService][getClientListDownloadStatus] Getting client list download status")
    backendConnector.getClientListDownloadStatus(clientListStatusRequest)
  }

  def initiateClientListDownload(initiateRequest: InitiateClientListDownloadRequest)
                                (implicit hc: HeaderCarrier): Future[InitiateClientListDownloadResponse] = {
    logger.debug("[ClientListService][initiateClientListDownload] Initiating client list download")
    backendConnector.initiateClientListDownload(initiateRequest)
  }

  def hasCisClient(hasCisClientRequest: HasCisClientRequest)
                  (implicit hc: HeaderCarrier): Future[HasClientResponse] = {
    logger.debug("[ClientListService][hasCisClient] Checking Cis Has Client")
    backendConnector.hasCisClient(hasCisClientRequest)
  }

  def hasPayeClient(hasPayeClientRequest: HasPayeClientRequest)
                   (implicit hc: HeaderCarrier): Future[HasClientResponse] = {
    logger.debug("[ClientListService][hasPayeClient] Checking Paye Has Client")
    backendConnector.hasPayeClient(hasPayeClientRequest)
  }

  def authoriseCisAgent(agentAuthoriseRequest: AgentAuthoriseRequest)
                       (implicit hc: HeaderCarrier): Future[AgentAuthoriseResponse] = {
    logger.debug("[ClientListService][authoriseCisAgent] Authorising Cis agent")
    backendConnector.authoriseCisAgent(agentAuthoriseRequest)
  }

  def authorisePayeAgent(agentAuthoriseRequest: AgentAuthoriseRequest)
                        (implicit hc: HeaderCarrier): Future[AgentAuthoriseResponse] = {
    logger.debug("[ClientListService][authorisePayeAgent] Authorising Paye agent")
    backendConnector.authorisePayeAgent(agentAuthoriseRequest)
  }
}
