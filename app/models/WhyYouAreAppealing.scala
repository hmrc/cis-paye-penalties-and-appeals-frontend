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

import play.api.i18n.Messages
import uk.gov.hmrc.govukfrontend.views.Aliases.{Hint, Text}
import uk.gov.hmrc.govukfrontend.views.viewmodels.radios.RadioItem

sealed trait WhyYouAreAppealing

object WhyYouAreAppealing extends Enumerable.Implicits {

  case object NoLongerEmployPeople extends WithName("1") with WhyYouAreAppealing
  case object DataOnReturnIncorrect extends WithName("2") with WhyYouAreAppealing
  case object SomeoneDied extends WithName("3") with WhyYouAreAppealing
  case object FilingExpectationIncorrect extends WithName("4") with WhyYouAreAppealing
  case object FiledReturnOnTime extends WithName("5") with WhyYouAreAppealing
  case object FireFlood extends WithName("6") with WhyYouAreAppealing
  case object SeriousIllness extends WithName("7") with WhyYouAreAppealing
  case object IssuesWithComputer extends WithName("8") with WhyYouAreAppealing
  case object MissedCorrectionEasement extends WithName("9") with WhyYouAreAppealing
  case object NotTrading extends WithName("10") with WhyYouAreAppealing
  case object Victim extends WithName("13") with WhyYouAreAppealing
  case object PaidOnTime extends WithName("14") with WhyYouAreAppealing
  case object NoEmployees extends WithName("15") with WhyYouAreAppealing
  case object TimeToPayApplies extends WithName("16") with WhyYouAreAppealing
  case object NoneOfThese extends WithName("17") with WhyYouAreAppealing
  case object Contractor extends WithName("18") with WhyYouAreAppealing
  case object NoLongerCis extends WithName("20") with WhyYouAreAppealing
  case object Unavailable extends WithName("21") with WhyYouAreAppealing
  case object ViralPandemic extends WithName("24") with WhyYouAreAppealing
  case object Divider extends WithName("divider") with WhyYouAreAppealing

  val values: Seq[WhyYouAreAppealing] = Seq(
    NoLongerEmployPeople, DataOnReturnIncorrect, SomeoneDied, FilingExpectationIncorrect,
    FiledReturnOnTime, FireFlood, SeriousIllness, IssuesWithComputer, MissedCorrectionEasement,
    NotTrading, Victim, PaidOnTime, NoEmployees, TimeToPayApplies, NoneOfThese,
    Contractor, NoLongerCis, Unavailable, ViralPandemic, Divider
  )
  
  val cisExcuseGroup1: Seq[WhyYouAreAppealing] = Seq(
    Unavailable, SeriousIllness, IssuesWithComputer, Victim, SomeoneDied, FireFlood
  )
  val cisPayeExcuseGroup3: Seq[WhyYouAreAppealing] = Seq(NoneOfThese)
  val cisExcuseGroup5: Seq[WhyYouAreAppealing] = Seq(NoLongerCis)
  val cisExcuseGroup6: Seq[WhyYouAreAppealing] = Seq(FiledReturnOnTime)
  val cisExcuseGroup7: Seq[WhyYouAreAppealing] = Seq(Contractor)

  val payeExcuseGroup1: Seq[WhyYouAreAppealing] = Seq(
    DataOnReturnIncorrect,
    FiledReturnOnTime,
    FilingExpectationIncorrect,
    FireFlood,
    MissedCorrectionEasement,
    NoEmployees,
    ViralPandemic,
    PaidOnTime,
    TimeToPayApplies
  )

  val payeExcuseGroup2: Seq[WhyYouAreAppealing] = Seq(
    SomeoneDied,
    SeriousIllness,
    IssuesWithComputer,
    Victim
  )

  val payeExcuseGroup4: Seq[WhyYouAreAppealing] = Seq(NoLongerEmployPeople)

  private val lookupMap: Map[String, WhyYouAreAppealing] =
    values.map(v => v.toString -> v).toMap

  def fromConfigCode(codes: Seq[String]): Seq[WhyYouAreAppealing] = {
    val orderedReasons = codes
      .filterNot(_ == NoneOfThese.toString)
      .flatMap(lookupMap.get)
    
    orderedReasons ++ Seq(Divider, NoneOfThese)
  }
  
  def options(reasons: Seq[WhyYouAreAppealing])(implicit messages: Messages): Seq[RadioItem] = reasons.zipWithIndex.map {
    case (Divider, index) =>
      RadioItem(
        content = Text(messages("site.or")),
        id      = Some(s"value_$index"),
        divider = Some(messages("site.or"))
      )
    case (NoneOfThese, index) =>
      RadioItem(
        content = Text(messages(s"whyYouAreAppealing.${NoneOfThese.toString}")),
        value   = Some(NoneOfThese.toString),
        id      = Some(s"value_$index"),
        hint    = Some(Hint(content = Text(messages(s"whyYouAreAppealing.17.hint"))))
      )
    case (value, index) =>
      RadioItem(
        content = Text(messages(s"whyYouAreAppealing.${value.toString}")),
        value   = Some(value.toString),
        id      = Some(s"value_$index"),
        hint    = value match {
          case MissedCorrectionEasement =>
            Some(Hint(content = Text(messages("whyYouAreAppealing.9.hint"))))
          case FilingExpectationIncorrect =>
            Some(Hint(content = Text(messages("whyYouAreAppealing.4.hint"))))
          case NoEmployees =>
            Some(Hint(content = Text(messages("whyYouAreAppealing.15.hint"))))
          case NoLongerEmployPeople =>
            Some(Hint(content = Text(messages("whyYouAreAppealing.1.hint"))))
          case TimeToPayApplies =>
            Some(Hint(content = Text(messages("whyYouAreAppealing.16.hint"))))
          case _ => None
        }
      )
  }

  implicit val enumerable: Enumerable[WhyYouAreAppealing] =
    Enumerable(values.map(v => v.toString -> v): _*)
}
