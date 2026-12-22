package br.gpca.hanafuda.players;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Random;

import br.gpca.hanafuda.kernel.Card;
import br.gpca.hanafuda.kernel.Enums.ErrorList;
import br.gpca.hanafuda.kernel.GameController;
import br.gpca.hanafuda.kernel.Player;
import br.gpca.hanafuda.kernel.Table;

/**
 * Agente MCTS (Monte Carlo Tree Search) com UCB1, prior heurístico e rollouts
 * epsilon-greedy com decaimento, adaptado do MctsAiAlgorithm (TCC Ana).
 */
public class MctsPlayer extends Player {

    private static final int ITERATIONS = 160;
    private static final int MAX_ROLLOUT_DEPTH = 6;
    private static final double EXPLORATION = 1.45;
    private static final double ROLLOUT_DECAY = 0.72;
    private static final double EPSILON_ROLLOUT = 0.18;
    private static final int BRANCH_LIMIT = 8;

    private final Random random = new Random();

    public MctsPlayer(GameController game) {
        super(game);
    }

    @Override
    public void move(Table table, Player otherPlayer) {
        List<Card> curHand = new ArrayList<Card>(hand.getCardPack());
        List<Card> curTable = new ArrayList<Card>(table.getCardPack());
        List<Card> curEarned = new ArrayList<Card>(earnedCards.getCardPack());

        MoveCandidate best = runMcts(curHand, curTable, curEarned, otherPlayer, false, ITERATIONS);
        if (best != null) {
            if (best.takenCard != null) {
                earnCards(best.playedCard, best.takenCard);
                if (getScore() >= GameController.MAX_GAME_SCORE) {
                    return;
                }
            } else {
                game.leaveOnTable(this, best.playedCard);
            }
        }

        // Parte 2: comprar do monte e decidir captura
        Card deckCard = null;
        if (game.buyFromDeck() == ErrorList.Success) {
            deckCard = game.getDeckCard();
        }
        if (deckCard == null) {
            return;
        }

        List<Card> deckHand = new ArrayList<Card>(1);
        deckHand.add(deckCard);
        List<Card> afterTable = new ArrayList<Card>(table.getCardPack());
        List<Card> afterEarned = new ArrayList<Card>(earnedCards.getCardPack());

        MoveCandidate deckMove = runMcts(deckHand, afterTable, afterEarned, otherPlayer, true, 64);
        if (deckMove != null && deckMove.takenCard != null) {
            earnDeckCards(deckCard, deckMove.takenCard);
        } else {
            game.leaveOnTable(this, deckCard);
        }
    }

    private MoveCandidate runMcts(List<Card> handCards, List<Card> tableCards, List<Card> capturedCards,
                                  Player opponent, boolean fromDeck, int iterations) {
        List<MoveCandidate> moves = orderedMoves(legalMoves(handCards, tableCards, capturedCards, opponent, fromDeck));
        if (moves.isEmpty()) {
            return null;
        }
        if (moves.size() == 1) {
            return moves.get(0);
        }

        List<MctsNode> roots = new ArrayList<MctsNode>(moves.size());
        for (int i = 0; i < moves.size(); i++) {
            MoveCandidate move = moves.get(i);
            ProjectedState next = applyMove(handCards, tableCards, capturedCards, move);
            roots.add(new MctsNode(null, move, next.hand, next.table, next.captured,
                    move.score, Math.max(1.0, move.priority + 50.0), opponent));
        }

        for (int i = 0; i < iterations; i++) {
            MctsNode selected = select(roots, opponent);
            double reward = selected.pathReward + rollout(selected.hand, selected.table, selected.captured, opponent, 0, ROLLOUT_DECAY);
            backpropagate(selected, reward);
        }

        MctsNode best = roots.get(0);
        for (int i = 1; i < roots.size(); i++) {
            MctsNode candidate = roots.get(i);
            if (candidate.averageReward() > best.averageReward()
                    || (candidate.averageReward() == best.averageReward() && candidate.visits > best.visits)) {
                best = candidate;
            }
        }
        return best.move;
    }

    private MctsNode select(List<MctsNode> roots, Player opponent) {
        int totalVisits = 0;
        for (int i = 0; i < roots.size(); i++) {
            totalVisits += roots.get(i).visits;
        }
        int parentVisits = Math.max(1, totalVisits);
        MctsNode current = roots.get(0);
        double bestUcb = current.ucbValue(parentVisits);
        for (int i = 1; i < roots.size(); i++) {
            double ucb = roots.get(i).ucbValue(parentVisits);
            if (ucb > bestUcb) {
                bestUcb = ucb;
                current = roots.get(i);
            }
        }
        while (current.isFullyExpanded() && !current.children.isEmpty()) {
            current = current.bestChild();
        }
        if (!current.isFullyExpanded()) {
            current = current.expand(opponent);
        }
        return current;
    }

    private double rollout(List<Card> handCards, List<Card> tableCards, List<Card> capturedCards,
                           Player opponent, int depth, double weight) {
        if (AiHeuristics.hasSpecialVictory(game, capturedCards)) {
            return 5000.0 * weight;
        }
        if (depth >= MAX_ROLLOUT_DEPTH || handCards.isEmpty()) {
            return evaluatePosition(capturedCards, opponent) * weight;
        }
        List<MoveCandidate> moves = orderedMoves(legalMoves(handCards, tableCards, capturedCards, opponent, false));
        if (moves.isEmpty()) {
            return evaluatePosition(capturedCards, opponent) * weight;
        }
        MoveCandidate chosen = rolloutMove(moves);
        ProjectedState next = applyMove(handCards, tableCards, capturedCards, chosen);
        return chosen.score * weight + rollout(next.hand, next.table, next.captured, opponent, depth + 1, weight * ROLLOUT_DECAY);
    }

    private MoveCandidate rolloutMove(List<MoveCandidate> moves) {
        if (random.nextDouble() > EPSILON_ROLLOUT) {
            return moves.get(0); // já ordenado por prioridade decrescente
        }
        double total = 0.0;
        for (int i = 0; i < moves.size(); i++) {
            total += Math.max(1.0, moves.get(i).priority + 60.0);
        }
        double cursor = random.nextDouble() * total;
        for (int i = 0; i < moves.size(); i++) {
            cursor -= Math.max(1.0, moves.get(i).priority + 60.0);
            if (cursor <= 0.0) {
                return moves.get(i);
            }
        }
        return moves.get(moves.size() - 1);
    }

    private void backpropagate(MctsNode node, double reward) {
        MctsNode current = node;
        while (current != null) {
            current.visits++;
            current.totalReward += reward;
            current = current.parent;
        }
    }

    private double evaluatePosition(List<Card> captured, Player opponent) {
        List<Card> oppEarned = opponent == null ? null : opponent.earnedCards.getCardPack();
        return AiHeuristics.evaluateCardsScore(game, captured)
                + AiHeuristics.yakuProgressScore(game, captured, oppEarned);
    }

    private List<MoveCandidate> legalMoves(List<Card> handCards, List<Card> tableCards,
                                           List<Card> capturedCards, Player opponent, boolean fromDeck) {
        List<MoveCandidate> captures = new ArrayList<MoveCandidate>();
        List<Card> oppEarned = opponent == null ? null : opponent.earnedCards.getCardPack();
        int baseScore = AiHeuristics.evaluateCardsScore(game, capturedCards);
        double baseProgress = AiHeuristics.yakuProgressScore(game, capturedCards, oppEarned);

        for (int i = 0; i < handCards.size(); i++) {
            Card hc = handCards.get(i);
            for (int j = 0; j < tableCards.size(); j++) {
                Card tc = tableCards.get(j);
                boolean matches = fromDeck ? game.canMatchFromDeck(hc, tc) : game.canMatchFromHand(hc, tc);
                if (!matches) {
                    continue;
                }
                List<Card> nextEarned = new ArrayList<Card>(capturedCards.size() + 2);
                nextEarned.addAll(capturedCards);
                nextEarned.add(hc);
                nextEarned.add(tc);

                int deltaScore = AiHeuristics.evaluateCardsScore(game, nextEarned) - baseScore;
                double deltaProgress = AiHeuristics.yakuProgressScore(game, nextEarned, oppEarned) - baseProgress;
                double deny = AiHeuristics.opponentThreatValue(game, tc, opponent, capturedCards) * 0.35;
                double moveScore = deltaScore + deltaProgress * 0.85 + deny;
                if (AiHeuristics.hasSpecialVictory(game, nextEarned)) {
                    moveScore += 5000.0;
                }
                captures.add(new MoveCandidate(hc, tc, moveScore, moveScore + hc.ken + tc.ken));
            }
        }

        if (!captures.isEmpty()) {
            return captures;
        }

        List<MoveCandidate> discards = new ArrayList<MoveCandidate>();
        for (int i = 0; i < handCards.size(); i++) {
            Card hc = handCards.get(i);
            double risk = AiHeuristics.discardRisk(game, hc, capturedCards, opponent);
            discards.add(new MoveCandidate(hc, null, -risk, -risk));
        }
        return discards;
    }

    private List<MoveCandidate> orderedMoves(List<MoveCandidate> moves) {
        Collections.sort(moves, new Comparator<MoveCandidate>() {
            @Override
            public int compare(MoveCandidate a, MoveCandidate b) {
                return Double.compare(b.priority, a.priority);
            }
        });
        if (moves.size() > BRANCH_LIMIT) {
            return new ArrayList<MoveCandidate>(moves.subList(0, BRANCH_LIMIT));
        }
        return moves;
    }

    private ProjectedState applyMove(List<Card> handCards, List<Card> tableCards,
                                     List<Card> capturedCards, MoveCandidate move) {
        List<Card> nextHand = new ArrayList<Card>(handCards);
        List<Card> nextTable = new ArrayList<Card>(tableCards);
        List<Card> nextCaptured = new ArrayList<Card>(capturedCards);

        nextHand.remove(move.playedCard);
        if (move.takenCard != null) {
            nextTable.remove(move.takenCard);
            nextCaptured.add(move.playedCard);
            nextCaptured.add(move.takenCard);
        } else {
            nextTable.add(move.playedCard);
        }
        return new ProjectedState(nextHand, nextTable, nextCaptured);
    }

    private final class MctsNode {
        final MctsNode parent;
        final MoveCandidate move;
        final List<Card> hand;
        final List<Card> table;
        final List<Card> captured;
        final List<MoveCandidate> unexpandedMoves;
        final List<MctsNode> children = new ArrayList<MctsNode>();
        final double pathReward;
        final double prior;
        int visits;
        double totalReward;

        MctsNode(MctsNode parent, MoveCandidate move, List<Card> hand, List<Card> table,
                 List<Card> captured, double pathReward, double prior, Player opponent) {
            this.parent = parent;
            this.move = move;
            this.hand = hand;
            this.table = table;
            this.captured = captured;
            this.pathReward = pathReward;
            this.prior = prior;
            this.unexpandedMoves = new ArrayList<MoveCandidate>(
                    orderedMoves(legalMoves(hand, table, captured, opponent, false)));
        }

        boolean isFullyExpanded() {
            return unexpandedMoves.isEmpty();
        }

        MctsNode expand(Player opponent) {
            if (unexpandedMoves.isEmpty()) {
                return this;
            }
            MoveCandidate nextMove = unexpandedMoves.remove(0);
            ProjectedState next = applyMove(hand, table, captured, nextMove);
            MctsNode child = new MctsNode(this, nextMove, next.hand, next.table, next.captured,
                    pathReward + nextMove.score, Math.max(1.0, nextMove.priority + 50.0), opponent);
            children.add(child);
            return child;
        }

        MctsNode bestChild() {
            MctsNode best = children.get(0);
            double bestVal = best.ucbValue(Math.max(1, visits));
            for (int i = 1; i < children.size(); i++) {
                double val = children.get(i).ucbValue(Math.max(1, visits));
                if (val > bestVal) {
                    bestVal = val;
                    best = children.get(i);
                }
            }
            return best;
        }

        double averageReward() {
            return visits == 0 ? 0.0 : totalReward / visits;
        }

        double ucbValue(int parentVisits) {
            if (visits == 0) {
                return prior + EXPLORATION * Math.sqrt(Math.log(parentVisits + 1.0));
            }
            double exploitation = averageReward();
            double exploration = Math.sqrt(Math.log(parentVisits + 1.0) / visits);
            return exploitation + EXPLORATION * exploration + prior / (visits + 1.0);
        }
    }

    private static final class MoveCandidate {
        final Card playedCard;
        final Card takenCard;
        final double score;
        final double priority;

        MoveCandidate(Card playedCard, Card takenCard, double score, double priority) {
            this.playedCard = playedCard;
            this.takenCard = takenCard;
            this.score = score;
            this.priority = priority;
        }
    }

    private static final class ProjectedState {
        final List<Card> hand;
        final List<Card> table;
        final List<Card> captured;

        ProjectedState(List<Card> hand, List<Card> table, List<Card> captured) {
            this.hand = hand;
            this.table = table;
            this.captured = captured;
        }
    }
}
