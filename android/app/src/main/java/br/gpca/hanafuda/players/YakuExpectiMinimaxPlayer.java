package br.gpca.hanafuda.players;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

import br.gpca.hanafuda.kernel.Card;
import br.gpca.hanafuda.kernel.Enums.ErrorList;
import br.gpca.hanafuda.kernel.GameController;
import br.gpca.hanafuda.kernel.Player;
import br.gpca.hanafuda.kernel.Table;

/**
 * Expecti-Minimax com heurística de progresso de yakus/combos e risco de descarte,
 * adaptado do ExpectiMinimaxAiAlgorithm (TCC Ana).
 */
public class YakuExpectiMinimaxPlayer extends Player {

    private static final int DEFAULT_DEPTH = 3;
    private static final int BRANCH_LIMIT = 6;

    public YakuExpectiMinimaxPlayer(GameController game) {
        super(game);
    }

    @Override
    public void move(Table table, Player otherPlayer) {
        List<Card> curHand = new ArrayList<Card>(hand.getCardPack());
        List<Card> curTable = new ArrayList<Card>(table.getCardPack());
        List<Card> curEarned = new ArrayList<Card>(earnedCards.getCardPack());

        MoveCandidate best = chooseBestMove(curHand, curTable, curEarned, otherPlayer, false);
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

        // Parte 2: comprar do monte e escolher melhor captura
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

        MoveCandidate deckMove = chooseBestMove(deckHand, afterTable, afterEarned, otherPlayer, true);
        if (deckMove != null && deckMove.takenCard != null) {
            earnDeckCards(deckCard, deckMove.takenCard);
        } else {
            game.leaveOnTable(this, deckCard);
        }
    }

    private MoveCandidate chooseBestMove(List<Card> handCards, List<Card> tableCards,
                                         List<Card> capturedCards, Player opponent, boolean fromDeck) {
        List<MoveCandidate> moves = orderedMoves(legalMoves(handCards, tableCards, capturedCards, opponent, fromDeck));
        if (moves.isEmpty()) {
            return null;
        }

        MoveCandidate best = null;
        double bestScore = Double.NEGATIVE_INFINITY;
        for (int i = 0; i < moves.size(); i++) {
            MoveCandidate move = moves.get(i);
            double score = maximize(handCards, tableCards, capturedCards, opponent, move, DEFAULT_DEPTH - 1);
            if (score > bestScore) {
                bestScore = score;
                best = move;
            }
        }
        return best;
    }

    private double maximize(List<Card> handCards, List<Card> tableCards, List<Card> capturedCards,
                            Player opponent, MoveCandidate move, int depth) {
        ProjectedState next = applyMove(handCards, tableCards, capturedCards, move);
        if (AiHeuristics.hasSpecialVictory(game, next.captured)) {
            return 5000.0;
        }
        double immediate = move.score;
        if (depth <= 0 || next.hand.isEmpty()) {
            return immediate + evaluatePosition(next.captured, opponent) * 0.5;
        }
        double chance = chanceValue(next, opponent, depth);
        return immediate + chance * 0.8;
    }

    private double chanceValue(ProjectedState state, Player opponent, int depth) {
        List<MoveCandidate> moves = orderedMoves(legalMoves(state.hand, state.table, state.captured, opponent, false));
        if (moves.isEmpty()) {
            return evaluatePosition(state.captured, opponent);
        }

        double totalWeight = 0.0;
        double weightedScore = 0.0;
        for (int i = 0; i < moves.size(); i++) {
            MoveCandidate move = moves.get(i);
            double weight = Math.max(1.0, move.priority + 50.0);
            ProjectedState next = applyMove(state.hand, state.table, state.captured, move);
            double branchScore = move.score;
            if (depth > 1 && !next.hand.isEmpty()) {
                branchScore += 0.65 * chanceValue(next, opponent, depth - 1);
            } else {
                branchScore += evaluatePosition(next.captured, opponent) * 0.45;
            }
            totalWeight += weight;
            weightedScore += weight * branchScore;
        }
        return totalWeight > 0.0 ? weightedScore / totalWeight : 0.0;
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
                double moveScore = deltaScore + deltaProgress * 0.9 + deny;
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
