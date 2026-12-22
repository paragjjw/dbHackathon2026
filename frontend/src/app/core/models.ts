// TypeScript interfaces mirroring the dbLens backend DTOs.

export type RiskTier = 'LOW' | 'MEDIUM' | 'HIGH' | 'CRITICAL';
export type Trend = 'IMPROVING' | 'STABLE' | 'WORSENING';
export type ResolutionStatus = 'NONE' | 'IN_PROGRESS' | 'RESOLVED';
export type Audience = 'OPS' | 'RM';

export interface RiskFactor {
  name: string;
  source: string;
  score: number;
  weightPct: number;
  weightedPoints: number;
  rationale: string;
}

export interface RiskScore {
  counterpartyId: string;
  settlementRiskScore: number;
  riskTier: RiskTier;
  relationshipHealthScore: number;
  primaryRootCause: string;
  totalCost90d: number;
  netBalance: number;
  netBalanceDirection: string;
  creditRiskExposure: number;
  trend: Trend;
  urgentFlags: string[];
  settlementFactors: RiskFactor[];
  relationshipFactors: RiskFactor[];
}

export interface WatchlistRow {
  rank: number;
  counterpartyId: string;
  name: string;
  type: string;
  relationshipManager: string;
  settlementRiskScore: number;
  riskTier: RiskTier;
  relationshipHealthScore: number;
  trend: Trend;
  primaryRootCause: string;
  totalCost90d: number;
  netBalance: number;
  netBalanceDirection: string;
  failSparkline: number[];
  urgentFlags: string[];
  resolutionStatus: ResolutionStatus;
  riskScore: RiskScore;
}

export interface Counterparty {
  id: string;
  legalName: string;
  shortName: string;
  type: string;
  domicile: string;
  relationshipManager: string;
  opsOwner: string;
  onboardedDate: string;
  aum: number;
  annualRevenueToBank: number;
  products: string[];
  resolutionStatus: ResolutionStatus;
}

export interface SettlementFail {
  failId: string;
  counterpartyId: string;
  tradeId: string;
  failDate: string;
  reason: string;
  notional: number;
  penaltyCost: number;
  resolved: boolean;
                }

                export interface CrmNote {
                  noteId: string;
                  counterpartyId: string;
                  timestamp: string;
                  author: string;
                  text: string;
                  sentiment: 'POSITIVE' | 'NEUTRAL' | 'NEGATIVE';
                }

                export interface FxHedge {
                  hedgeId: string;
                  counterpartyId: string;
                  currencyPair: string;
                  notional: number;
                  expiry: string;
                  markToMarket: number;
                }

                export interface Trade {
                  tradeId: string;
                  counterpartyId: string;
                  tradeDate: string;
                  valueDate: string;
                  instrument: string;
                  currency: string;
                  notional: number;
                  status: string;
                  failReason: string | null;
                }

                export interface Claim {
                  claimId: string;
                  counterpartyId: string;
                  raisedDate: string;
                  direction: 'RECEIVABLE' | 'PAYABLE';
                  amount: number;
                  status: string;
                  description: string;
                }

                export interface Investment {
                  investmentId: string;
                  counterpartyId: string;
                  product: string;
                  category: string;
                  currency: string;
                  notional: number;
                  marketValue: number;
                  unrealizedPnl: number;
                }

                export interface ReportCard {
                  counterparty: Counterparty;
                  riskScore: RiskScore;
                  recentFails: SettlementFail[];
                  failedTrades: Trade[];
                  claims: Claim[];
                  rootCauseBreakdown: Record<string, number>;
                  failSparkline: number[];
                  anomalies: string[];
                  aiSummary: string;
                  aiProvider: string;
                  dataSourceCount: number;
                }

                export interface RmBrief {
                  counterparty: Counterparty;
                  meetingHeader: string;
                  riskScore: RiskScore;
                  urgentItems: string[];
                  aiSummary: string;
                  nextBestActions: string[];
                  crossSellHighlight: string | null;
                  recentNotes: CrmNote[];
                  hedges: FxHedge[];
                  investments: Investment[];
                  grossClaimExposure: number;
                  totalInvestmentValue: number;
                  dataSources: string[];
                  aiProvider: string;
                }

                export type MeetingStatus = 'PAST' | 'UPCOMING';

                export interface Meeting {
                  meetingId: string;
                              counterpartyId: string;
                              counterpartyName: string;
                              rmName: string;
                              title: string;
                              scheduledAt: string;
                              status: MeetingStatus;
                              outcomeLogged: boolean;
                              outcomeSummary: string | null;
                            }

                            export interface ScheduleMeetingRequest {
                              counterpartyId: string;
                              rmName: string;
                              title: string;
                              scheduledAt: string;
                            }

                            export interface TranscriptAnalysisRequest {
                              counterpartyId: string;
                              transcript: string;
                            }

                            export interface TranscriptAnalysisResponse {
                              meetingOutcomes: string[];
                              keyDiscussionPoints: string[];
                              actionItems: string[];
                              risksAndConcerns: string[];
                              followUpRecommendations: string[];
                              suggestedSummary: string;
                              suggestedActionTaken: string;
                              provider: string;
                            }

                            export interface MeetingOutcomeRequest {
                              rmName: string;
                              summary: string;
                              actionTaken: string;
                              meetingId?: string | null;
                            }

                            export interface MeetingOutcomeResponse {
                              counterpartyId: string;
                              outcomeId: string;
                              createdNote: CrmNote;
                              resolutionStatus: ResolutionStatus;
                              updatedRiskScore: RiskScore;
                            }

                            // ---- dbLens AI Copilot & Data Quality ----

                            export interface CopilotTurn {
                              role: 'user' | 'assistant';
                              content: string;
                            }

                            export interface CopilotRequest {
                              question: string;
                              counterpartyId?: string | null;
                              history?: CopilotTurn[];
                            }

                            export interface CopilotResponse {
                              question: string;
                              counterpartyId: string | null;
                              executiveSummary: string;
                              internalDataAnalysis: string[];
                              marketNewsExternal: string[];
                              dataQualityFindings: string[];
                              enrichedDataObservations: string[];
                              risksAndOpportunities: string[];
                              recommendedActions: string[];
                              suggestedFollowUps: string[];
                              provider: string;
                              live: boolean;
                              generatedAt: string;
                            }

                            export interface DataQualityFinding {
                              category: string;
                              severity: string;
                              entity: string;
                              detail: string;
                                     suggestedFix: string;
                                   }

                                   export interface DataQualityReport {
                                     counterpartiesScanned: number;
                                     recordsScanned: number;
                                     completenessScorePct: number;
                                     coverageScorePct: number;
                                     qualityScorePct: number;
                                     countsByCategory: Record<string, number>;
                                     findings: DataQualityFinding[];
                                     cleansingRules: string[];
                                     enrichmentSuggestions: string[];
                                   }
