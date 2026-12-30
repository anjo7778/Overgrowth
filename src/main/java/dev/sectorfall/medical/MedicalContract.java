package dev.sectorfall.medical;

import java.util.Objects;

/** Minimal v0.5 boundary. Timers, wounds, items and gameplay are deliberately absent. */
public final class MedicalContract {
    /** Casual accepts either care kind. Tactical and Simulation require the matching kind. */
    public enum Mode {
        CASUAL, TACTICAL, SIMULATION;
        public static final Mode DEFAULT=TACTICAL;
    }
    public enum Care { INJURY, REPAIR }
    public enum State { ACTIVE, INCAPACITATED, LOST }

    @FunctionalInterface
    public interface LossListener { void onFinalLoss(String lifeId); }

    /**
     * One life, confined to the host thread. Create a new instance with a new ID per deployment.
     * The loss is committed before the listener runs, so repeated or re-entrant calls never
     * notify twice. A listener that throws is not called again.
     */
    public static final class Life {
        private final String id;
        private final Mode mode;
        private final Care care;
        private final boolean recoverable;
        private final LossListener listener;
        private State state=State.ACTIVE;

        public Life(String id,Mode mode,Care care,boolean recoverable,LossListener listener) {
            if(id==null || id.isBlank())throw new IllegalArgumentException("Invalid life ID");
            this.id=id;
            this.mode=Objects.requireNonNull(mode);
            this.care=Objects.requireNonNull(care);
            this.recoverable=recoverable;
            this.listener=Objects.requireNonNull(listener);
        }

        public State state() { return state; }

        /** An unrecoverable life is lost at once. Returns whether the state changed. */
        public boolean incapacitate() {
            if(state!=State.ACTIVE)return false;
            if(!recoverable)return lose();
            state=State.INCAPACITATED;
            return true;
        }

        public boolean recover(Care supplied) {
            Objects.requireNonNull(supplied);
            if(state!=State.INCAPACITATED || mode!=Mode.CASUAL && supplied!=care)return false;
            state=State.ACTIVE;
            return true;
        }

        public boolean lose() {
            if(state==State.LOST)return false;
            state=State.LOST;
            listener.onFinalLoss(id);
            return true;
        }
    }

    private MedicalContract(){}
}
