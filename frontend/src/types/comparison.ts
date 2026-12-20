export interface MethodStatistics {

    className: string;

    methodName: string;

    invocationCount: number;

    inclusiveTime: number;

    exclusiveTime: number;

    failedInvocations: number;

}

export interface MethodComparisonResult {

    key: string;

    className: string;

    methodName: string;

    originalCalls: number;

    replayCalls: number;

    originalInclusiveTime: number;

    replayInclusiveTime: number;

    originalExclusiveTime: number;

    replayExclusiveTime: number;

    originalFailures: number;

    replayFailures: number;

    timeSaved: number;

    improvementPercentage: number | null;

    result:
        | 'IMPROVED'
        | 'REGRESSED'
        | 'UNCHANGED'
        | 'ADDED'
        | 'REMOVED';

}