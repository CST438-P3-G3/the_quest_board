//Mock data for performing UI tests

export const USE_MOCK_DATA = true

export const mockHouseholds = [
    {
        id: '11111111-1111-1111-1111-111111111111',
        name: 'Bunny Field'
    },
    {
        id: '22222222-2222-2222-2222-222222222222',
        name: 'A Burrow'
    },
];

//Mock leaderboards for the two households
export const mockLeaderboards = [
    {
        householdId: '11111111-1111-1111-1111-111111111111',
        leaderboard: [
            {
                userId: '1',
                username: 'Bnuuy',
                totalScore: 35
            },
            {
                userId: '2',
                username: 'Bnuy',
                totalScore: 28
            },
            {
                userId: '3',
                username: 'Bunny3',
                totalScore: 22
            },
            {
                userId: '4',
                username: 'Lazybun',
                totalScore: 3
            }
        ],
    },
    {
        householdId: '22222222-2222-2222-2222-222222222222',
        leaderboard: [
            {
                userId: '1',
                username: 'Bnuuy',
                totalScore: 35
            },
            {
                userId: '2',
                username: 'Bnuy',
                totalScore: 28
            },
            {
                userId: '3',
                username: 'Bunny3',
                totalScore: 22
            },
            {
                userId: '4',
                username: 'Lazybun',
                totalScore: 3
            },
            {
                userId: '5',
                username: 'Lazierbun',
                totalScore: 0
            }
        ],
    }
];