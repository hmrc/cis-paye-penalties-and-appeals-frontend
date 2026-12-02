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

package models

sealed trait PenaltyType

object PenaltyType extends Enumerable.Implicits {
  
  case object CIS3 extends WithName("CIS3") with PenaltyType
  case object CIS4 extends WithName("CIS4") with PenaltyType
  case object CIS5 extends WithName("CIS5") with PenaltyType
  case object CIS6 extends WithName("CIS6") with PenaltyType
  
  def fromCode(code: String): Option[PenaltyType] =
    code match {
      case CIS3.toString => Some(CIS3)
      case CIS4.toString => Some(CIS4)
      case CIS5.toString => Some(CIS5)
      case CIS6.toString => Some(CIS6)
      case _ => None
    }
}
