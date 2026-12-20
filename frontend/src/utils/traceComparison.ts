import type {
    TraceTreeNode
} from '../types/trace';

import type {
    MethodStatistics,
    MethodComparisonResult
} from '../types/comparison';

export function calculateExclusiveTime(
    node: TraceTreeNode
): number {

    const childExecutionTime =
        node.children.reduce(
            (total, child) =>
                total + child.executionTime,
            0
        );

    return Math.max(
        0,
        node.executionTime - childExecutionTime
    );
}

export function aggregateMethods(
    nodes: TraceTreeNode[]
): Map<string, MethodStatistics> {

    const statistics =
        new Map<string, MethodStatistics>();

    function visit(node: TraceTreeNode) {

        const key =
            `${node.className}.${node.methodName}`;

        const exclusiveTime =
            calculateExclusiveTime(node);

        const existing = statistics.get(key);

        if (existing) {

            existing.invocationCount++;

            existing.inclusiveTime +=
                node.executionTime;

            existing.exclusiveTime +=
                exclusiveTime;

            if (node.failed) {
                existing.failedInvocations++;
            }

        } else {

            statistics.set(key, {

                className: node.className,

                methodName: node.methodName,

                invocationCount: 1,

                inclusiveTime: node.executionTime,

                exclusiveTime,

                failedInvocations:
                    node.failed ? 1 : 0

            });
        }

        node.children.forEach(visit);
    }

    nodes.forEach(visit);

    return statistics;
}

export function compareTraceTrees(

    originalTree: TraceTreeNode[],

    replayTree: TraceTreeNode[]

): MethodComparisonResult[] {

    const originalMethods =
        aggregateMethods(originalTree);

    const replayMethods =
        aggregateMethods(replayTree);

    const methodKeys = new Set([

        ...originalMethods.keys(),

        ...replayMethods.keys()

    ]);

    const comparisons:
        MethodComparisonResult[] = [];

    methodKeys.forEach(key => {

        const original =
            originalMethods.get(key);

        const replay =
            replayMethods.get(key);

        const originalExclusiveTime =
            original?.exclusiveTime ?? 0;

        const replayExclusiveTime =
            replay?.exclusiveTime ?? 0;

        const timeSaved =
            originalExclusiveTime -
            replayExclusiveTime;

        const improvementPercentage =

            originalExclusiveTime > 0

                ? timeSaved /
                originalExclusiveTime * 100

                : null;

        let result:
            MethodComparisonResult['result'];

        if (!original) {

            result = 'ADDED';

        } else if (!replay) {

            result = 'REMOVED';

        } else if (timeSaved > 0) {

            result = 'IMPROVED';

        } else if (timeSaved < 0) {

            result = 'REGRESSED';

        } else {

            result = 'UNCHANGED';

        }

        comparisons.push({

            key,

            className:
                original?.className ??
                replay?.className ??
                '',

            methodName:
                original?.methodName ??
                replay?.methodName ??
                '',

            originalCalls:
                original?.invocationCount ?? 0,

            replayCalls:
                replay?.invocationCount ?? 0,

            originalInclusiveTime:
                original?.inclusiveTime ?? 0,

            replayInclusiveTime:
                replay?.inclusiveTime ?? 0,

            originalExclusiveTime,

            replayExclusiveTime,

            originalFailures:
                original?.failedInvocations ?? 0,

            replayFailures:
                replay?.failedInvocations ?? 0,

            timeSaved,

            improvementPercentage,

            result

        });

    });

    return comparisons.sort(

        (a, b) =>
            Math.abs(b.timeSaved) -
            Math.abs(a.timeSaved)

    );
}