package br.gpca.hanafuda.players;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

import br.gpca.hanafuda.kernel.Card;
import br.gpca.hanafuda.kernel.Enums.ErrorList;
import br.gpca.hanafuda.kernel.GameController;
import br.gpca.hanafuda.kernel.Player;
import br.gpca.hanafuda.kernel.Table;

/**
 * Agente IS-MCTS (Information Set / Determinized Monte Carlo Tree Search):
 * trata explicitamente a informação imperfeita do Hanafuda sorteando, a cada
 * iteração, uma mão plausível para o oponente e a ordem do monte a partir das
 * cartas invisíveis, simulando turnos alternados entre IA e oponente.
 */
public class IsMctsPlayer extends Player {

    private static final int HAND_ITERATIONS = 120;
    private static final int DECK_ITERATIONS = 60;
    private static final int MAX_SIM_TURNS = 6;
    private static final double UCB_C = 1.4;
    private static final double ROLLOUT_EPSILON = 0.2;

    private final Random random = new Random();

    public IsMctsPlayer(GameController game) {
        super(game);
    }

    @Override
    public void move(Table table, Player otherPlayer) {
        List<Card> curHand = new ArrayList<Card>(hand.getCardPack());
        List<Card> curTable = new ArrayList<Card>(table.getCardPack());
        List<Card> curEarned = new ArrayList<Card>(earnedCards.getCardPack());
        List<Card> oppEarned = new ArrayList<Card>(otherPlayer.earnedCards.getCardPack());
        List<Card> invisible = AiHeuristics.invisibleCards(game, this, otherPlayer);
        int oppHandSize = otherPlayer.hand.getCardsSize();

        List<MovePair> rootMoves = generateLegalMoves(curHand, curTable, false);
        if (!rootMoves.isEmpty()) {
            MovePair chosen = selectViaIsMcts(rootMoves, curHand, curTable, curEarned, oppEarned,
                    invisible, oppHandSize, false, HAND_ITERATIONS);
            if (chosen != null) {
                if (chosen.tableCard != null) {
                    earnCards(chosen.playedCard, chosen.tableCard);
                    if (getScore() >= GameController.MAX_GAME_SCORE) {
                        return;
                    }
                } else {
                    game.leaveOnTable(this, chosen.playedCard);
                }
            }
        }

        // Parte 2: comprar do monte e decidir captura via IS-MCTS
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
        List<Card> afterInvisible = AiHeuristics.invisibleCards(game, this, otherPlayer);
        afterInvisible.remove(deckCard);

        List<MovePair> deckMoves = generateLegalMoves(deckHand, afterTable, true);
        MovePair chosenDeck = selectViaIsMcts(deckMoves, deckHand, afterTable, afterEarned, oppEarned,
                afterInvisible, oppHandSize, true, DECK_ITERATIONS);
        if (chosenDeck != null && chosenDeck.tableCard != null) {
            earnDeckCards(deckCard, chosenDeck.tableCard);
        } else {
            game.leaveOnTable(this, deckCard);
        }
    }

    private MovePair selectViaIsMcts(List<MovePair> rootMoves, List<Card> myHand, List<Card> tableCards,
                                     List<Card> myEarned, List<Card> oppEarned, List<Card> invisiblePool,
                                     int oppHandSize, boolean isDeckPhase, int iterations) {
        if (rootMoves.isEmpty()) {
            return null;
        }
        if (rootMoves.size() == 1) {
            return rootMoves.get(0);
        }

        int n = rootMoves.size();
        int[] visits = new int[n];
        double[] totalScore = new double[n];

        for (int iter = 0; iter < iterations; iter++) {
            int idx = pickUcbIndex(visits, totalScore, iter + 1);
            MovePair rootMove = rootMoves.get(idx);

            // Determinização: sorteia mão oculta do oponente e ordem do monte
            List<Card> shuffled = new ArrayList<Card>(invisiblePool);
            Collections.shuffle(shuffled, random);

            int actualOppHand = Math.min(oppHandSize, shuffled.size());
            List<Card> simOppHand = new ArrayList<Card>(shuffled.subList(0, actualOppHand));
            List<Card> simDeck = new ArrayList<Card>(shuffled.subList(actualOppHand, shuffled.size()));

            List<Card> simMyHand = new ArrayList<Card>(myHand);
            List<Card> simTable = new ArrayList<Card>(tableCards);
            List<Card> simMyEarned = new ArrayList<Card>(myEarned);
            List<Card> simOppEarned = new ArrayList<Card>(oppEarned);

            // Aplica jogada raiz
            applyMove(simMyHand, simTable, simMyEarned, rootMove);

            if (AiHeuristics.hasSpecialVictory(game, simMyEarned)) {
                visits[idx]++;
                totalScore[idx] += 2000.0;
                continue;
            }

            // Se estava na fase de mão, simula a compra do monte do próprio turno
            if (!isDeckPhase && !simDeck.isEmpty()) {
                Card drawn = simDeck.remove(simDeck.size() - 1);
                simulateDeckStep(drawn, simTable, simMyEarned, simOppEarned);
            }

            // Simula turnos alternados (Oponente -> IA -> Oponente -> ...)
            boolean myTurn = false;
            for (int ply = 0; ply < MAX_SIM_TURNS; ply++) {
                if (AiHeuristics.hasSpecialVictory(game, simMyEarned)
                        || AiHeuristics.hasSpecialVictory(game, simOppEarned)) {
                    break;
                }
                if (simDeck.size() <= GameController.MINIMUM_CARDS) {
                    break;
                }
                List<Card> activeHand = myTurn ? simMyHand : simOppHand;
                List<Card> activeEarned = myTurn ? simMyEarned : simOppEarned;
                List<Card> otherEarned = myTurn ? simOppEarned : simMyEarned;
                if (activeHand.isEmpty()) {
                    break;
                }

                MovePair stepMove = chooseRolloutMove(activeHand, simTable, activeEarned, otherEarned, false);
                if (stepMove != null) {
                    applyMove(activeHand, simTable, activeEarned, stepMove);
                }
                if (AiHeuristics.hasSpecialVictory(game, activeEarned)) {
                    break;
                }
                if (!simDeck.isEmpty()) {
                    Card drawn = simDeck.remove(simDeck.size() - 1);
                    simulateDeckStep(drawn, simTable, activeEarned, otherEarned);
                }
                myTurn = !myTurn;
            }

            double reward = evaluateAdvantage(simMyEarned, simOppEarned);
            visits[idx]++;
            totalScore[idx] += reward;
        }

        int bestIdx = 0;
        double bestAvg = visits[0] > 0 ? totalScore[0] / visits[0] : Double.NEGATIVE_INFINITY;
        for (int i = 1; i < n; i++) {
            double avg = visits[i] > 0 ? totalScore[i] / visits[i] : Double.NEGATIVE_INFINITY;
            if (avg > bestAvg) {
                bestAvg = avg;
                bestIdx = i;
            }
        }
        return rootMoves.get(bestIdx);
    }

    private int pickUcbIndex(int[] visits, double[] totalScore, int totalIter) {
        for (int i = 0; i < visits.length; i++) {
            if (visits[i] == 0) {
                return i;
            }
        }
        int bestIdx = 0;
        double bestUcb = Double.NEGATIVE_INFINITY;
        double logN = Math.log(totalIter);
        for (int i = 0; i < visits.length; i++) {
            double avg = totalScore[i] / visits[i];
            double ucb = avg + UCB_C * 120.0 * Math.sqrt(logN / visits[i]);
            if (ucb > bestUcb) {
                bestUcb = ucb;
                bestIdx = i;
            }
        }
        return bestIdx;
    }

    private void simulateDeckStep(Card drawn, List<Card> simTable, List<Card> activeEarned, List<Card> otherEarned) {
        List<Card> one = new ArrayList<Card>(1);
        one.add(drawn);
        MovePair deckMove = chooseRolloutMove(one, simTable, activeEarned, otherEarned, true);
        if (deckMove != null && deckMove.tableCard != null) {
            simTable.remove(deckMove.tableCard);
            activeEarned.add(drawn);
            activeEarned.add(deckMove.tableCard);
        } else {
            simTable.add(drawn);
        }
    }

    private MovePair chooseRolloutMove(List<Card> activeHand, List<Card> simTable,
                                       List<Card> activeEarned, List<Card> otherEarned, boolean fromDeck) {
        List<MovePair> legal = generateLegalMoves(activeHand, simTable, fromDeck);
        if (legal.isEmpty()) {
            return null;
        }
        if (legal.size() == 1 || random.nextDouble() < ROLLOUT_EPSILON) {
            return legal.get(random.nextInt(legal.size()));
        }

        MovePair best = legal.get(0);
        double bestVal = Double.NEGATIVE_INFINITY;
        for (int i = 0; i < legal.size(); i++) {
            MovePair mp = legal.get(i);
            double val;
            if (mp.tableCard != null) {
                val = mp.playedCard.ken + mp.tableCard.ken;
                if (Card.isAShikoPossibility(mp.playedCard) || Card.isAShikoPossibility(mp.tableCard)) {
                    val += 40.0;
                }
                if (Card.isANanatanPossibilty(mp.playedCard) || Card.isANanatanPossibilty(mp.tableCard)) {
                    val += 20.0;
                }
                if (AiHeuristics.countFamily(activeEarned, mp.tableCard.family) >= 2) {
                    val += 25.0;
                }
                if (AiHeuristics.countFamily(otherEarned, mp.tableCard.family) >= 2) {
                    val += 20.0;
                }
            } else {
                val = -(mp.playedCard.ken * 2.0 + (mp.playedCard.ID == GameController.BOGEYMAN ? 60.0 : 0.0));
            }
            if (val > bestVal) {
                bestVal = val;
                best = mp;
            }
        }
        return best;
    }

    private double evaluateAdvantage(List<Card> simMyEarned, List<Card> simOppEarned) {
        if (AiHeuristics.hasSpecialVictory(game, simMyEarned)) {
            return 2000.0;
        }
        if (AiHeuristics.hasSpecialVictory(game, simOppEarned)) {
            return -2000.0;
        }
        int myScore = AiHeuristics.evaluateCardsScore(game, simMyEarned);
        int oppScore = AiHeuristics.evaluateCardsScore(game, simOppEarned);
        double myProg = AiHeuristics.yakuProgressScore(game, simMyEarned, simOppEarned);
        double oppProg = AiHeuristics.yakuProgressScore(game, simOppEarned, simMyEarned);
        return (myScore - oppScore) + 0.35 * (myProg - oppProg);
    }

    private List<MovePair> generateLegalMoves(List<Card> handCards, List<Card> tableCards, boolean fromDeck) {
        List<MovePair> captures = new ArrayList<MovePair>();
        for (int i = 0; i < handCards.size(); i++) {
            Card hc = handCards.get(i);
            for (int j = 0; j < tableCards.size(); j++) {
                Card tc = tableCards.get(j);
                boolean matches = fromDeck ? game.canMatchFromDeck(hc, tc) : game.canMatchFromHand(hc, tc);
                if (matches) {
                    captures.add(new MovePair(hc, tc));
                }
            }
        }
        if (!captures.isEmpty()) {
            return captures;
        }
        List<MovePair> discards = new ArrayList<MovePair>(handCards.size());
        for (int i = 0; i < handCards.size(); i++) {
            discards.add(new MovePair(handCards.get(i), null));
        }
        return discards;
    }

    private void applyMove(List<Card> activeHand, List<Card> simTable, List<Card> activeEarned, MovePair move) {
        activeHand.remove(move.playedCard);
        if (move.tableCard != null) {
            simTable.remove(move.tableCard);
            activeEarned.add(move.playedCard);
            activeEarned.add(move.tableCard);
        } else {
            simTable.add(move.playedCard);
        }
    }

    private static final class MovePair {
        final Card playedCard;
        final Card tableCard;

        MovePair(Card playedCard, Card tableCard) {
            this.playedCard = playedCard;
            this.tableCard = tableCard;
        }
    }
}
