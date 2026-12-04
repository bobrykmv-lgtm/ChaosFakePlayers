public void tickBot(LivingEntity body, BotSession session, long now) {
        if (now >= session.getNextDecisionEpochMs()) {
            brain.thinkAndChooseTarget(body, session, now);
        }

        if (session.getFood() > 0 && body.getHealth() < 18.0) {
            session.consumeFood(1);
            body.setHealth(Math.min(20.0, body.getHealth() + 4.0));
        }

        craftAndEquip(body, session);

        if (body.getHealth() <= config.getRetreatHealthThreshold()) {
            retreat(body, session, now);
            return;
        }

        LivingEntity combatTarget = resolveCombatTarget(body, session);
        if (combatTarget != null) {
            attackTarget(body, session, combatTarget, now);
            return;
        }

        Item nearestItem = plugin.findNearestPickupItem(body.getLocation());
        if (nearestItem != null && body.getHealth() > config.getRetreatHealthThreshold() + 2.0) {
            moveToward(body, session, nearestItem.getLocation(), 0.27);
            return;
        }

        if (now < session.getPauseUntilEpochMs()) {
            lookSlightlyAround(body);
            return;
        }

        switch (session.getCurrentGoal()) {
            case CHOP_WOOD -> handleWoodcutting(body, session, now);
            case MINE_ORES -> handleMining(body, session, now);
            case BUILD_SHELTER -> handleBuilding(body, session, now);
            case RAID_BASES -> handleRaiding(body, session, now);
            case GO_NETHER -> handleDimensionTravel(body, session, true);
            case GO_END -> handleDimensionTravel(body, session, false);
            case TRADE_PLAYERS -> handleTradeApproach(body, session);
            case FORM_ALLIANCE, PVP_HUNT -> handleRoamOrHunt(body, session);
        }
    }
