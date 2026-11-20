Require Import Beat.
Require Import Ensembles.


Require Import Reals.
Open Scope R_scope.
Require Import Relations.


Require Import List.
Import ListNotations.

Inductive Pattern :=
| beat : Beat -> Pattern
| fast : R -> Pattern -> Pattern
| delay : R -> Pattern -> Pattern
| cat : Pattern -> Pattern -> Pattern
| stack : Pattern -> Pattern -> Pattern
| loop : nat -> Pattern -> Pattern.


Fixpoint loop_helper (n: nat) (du: R) (e:EventSet) : EventSet :=
    match n with
    | 0 => noEvent
    | S n => Union event e (linearTransform du 1 (loop_helper n du e))
    end.


Fixpoint dur (p : Pattern) : R :=
  match p with
  | beat _ => 1
  | fast f p => dur p / f
  | delay d p => dur p + d
  | cat p1 p2 => dur p1 + dur p2
  | stack p1 p2 => Rmax (dur p1) (dur p2)
  | loop n q => INR n * dur q
  end.

Fixpoint denot_p (p : Pattern) : EventSet :=
  match p with
  | beat b => denot_b b
  | fast f p => linearTransform 0 (1 / f) (denot_p p)
  | delay d p => linearTransform d 1 (denot_p p)
  | cat p1 p2 => Union event (denot_p p1) (linearTransform (dur p1) 1 (denot_p p2))
  | stack p1 p2 => Union event (denot_p p1) (denot_p p2)
  | loop n p => loop_helper n (dur p) (denot_p p)
  end.


(* merge events for stack, in right order *)
Fixpoint merge_ev (A B : Schedule) : Schedule :=
    match A with
    | [] => B
    | a :: A0 =>
        (fix loop (B : Schedule) : Schedule :=
            match B with
            | [] => A
            | b :: B0 => 
                if Rle_dec (start b) (start a)
                then a :: merge_ev A0 B
                else b :: loop B0
            end
        ) B
    end.



Definition PatPW := list (Pattern * R * R).

Inductive step_p : (PatPW * Schedule) -> (PatPW * Schedule) -> Prop :=
| PBeat: forall b st sc du W T T',
    step* ([(b, st, sc)], T) ([], T') ->
    step_p ((beat b, st, du) :: W, T) (W, T') 
| PFast : forall f q st sc W T,
    step_p ((fast f q, st, sc) :: W, T) ((q, st, sc / f) :: W, T)
| PDelay : forall d q st sc W T,
    step_p ((delay d q, st, sc) :: W, T) ((q, st + sc * d, sc) :: W, T)
| PCat : forall q1 q2 st sc W T,
    (* #ideally we could compute dur q1 lazily, to only focus on q1 (and add the delay after). mightt be unusefuly hard  *)
    step_p ((cat q1 q2, st, sc) :: W, T)
          ((q1, st, sc) :: (q2, st + sc * dur q1, sc) :: W, T)
| PStack : forall q1 q2 st sc W T T1 T2,
    (* eval both to termination, then merge *)
    clos_refl_trans (PatPW * Schedule)%type step_p ([(q1, st, sc)], []) ([], T1) ->
    clos_refl_trans (PatPW * Schedule)%type step_p ([(q2, st, sc)], []) ([], T2) ->
    step_p ((stack q1 q2, st, sc) :: W, T) (W, merge_ev T1 T2 ++ T)
| PLoopNil : forall q st sc W T,
    step_p ((loop 0%nat q, st, sc) :: W, T) (W,T)
| PLoop : forall n q st sc W T,
    step_p ((loop (S n) q, st, sc) :: W, T) 
    ((q, st, sc) :: (loop n q, st + sc * dur q, sc) :: W, T). 

Notation "'step_p*'" := (clos_refl_trans (PatPW * Schedule)%type step_p).

(* ================= Lemmas ================= *)
Lemma lt_shift : forall st sc d A e,
  linearTransform st sc (linearTransform d 1 A) e <->
  linearTransform (st + sc * d) sc A e.
Proof. 
    intros. 
    rewrite lt_compose.
    replace (sc * 1) with sc by ring.
    reflexivity.
Qed.


Lemma lt_scale : forall st sc f A e,
  linearTransform st sc (linearTransform 0 (1 / f) A) e <->
  linearTransform st (sc / f) A e.
Proof.
    intros.
    rewrite lt_compose.
    replace (st + sc * 0) with st by ring.
    replace (sc * (1/f)) with (sc/f).
    reflexivity.
    rewrite Rdiv_def.
    rewrite Rdiv_1_l.
    congruence.
Qed.

    

Lemma merge_In : forall A B e, In e (merge_ev A B) <-> In e A \/ In e B.
Proof.
induction A; simpl; intros.
- firstorder.
- induction B; simpl; intros.
    + firstorder.
    + destruct (Rle_dec (start a0) (start a)).
        * simpl.
        rewrite IHA.
        simpl. Search "or_assoc". 
        rewrite or_assoc.
        reflexivity.
        * simpl. rewrite IHB.
            repeat rewrite or_assoc.
            firstorder.
Qed.
            


Lemma step_p_frame : forall W T W' T' W2,
  step_p* (W, T) (W', T') -> step_p* (W ++ W2, T) (W' ++ W2, T').
Proof.
    intros.
    remember (W, T) as x eqn:Ex.
    remember (W', T') as y eqn:Ey.
    revert W T W' T' Ex Ey.
    induction H; intros; subst.
    - apply rt_step. inversion H; subst; simpl; try constructor.
        + eapply PBeat. exact H1.
        + assumption.
        + assumption.
    - inversion Ey; subst. apply rt_refl.
    - destruct y.
    eapply rt_trans.
    + eapply IHclos_refl_trans1; firstorder.
    + eapply IHclos_refl_trans2; firstorder.
Qed.

(* a pattern runs to final schedule T if it steps* to T, 
and events in T are either in start schedule T0, or is described with denot (scaled and shifted) *)
Definition Runs (p : Pattern) (st sc : R) (T0 T : Schedule) : Prop :=
  step_p* ([(p, st, sc)], T0) ([], T) /\
  forall e, In e T <-> In e T0 \/ linearTransform st sc (denot_p p) e.

Lemma run_loop : forall p,
  (forall st sc T0, exists T, Runs p st sc T0 T) ->
  forall n st sc T0, exists T, Runs (loop n p) st sc T0 T.
Proof. 
induction n; simpl; intros; unfold Runs in *.
    - eexists.
    split.
      + eapply rt_step.
      eapply PLoopNil.
      + firstorder.
    - specialize (H st sc T0) as [T [Ha Hb]].
      specialize (IHn (st + sc *dur p) sc T) as [T' [IHa IHb]].
      eexists.
      split.
      + eapply rt_trans. apply rt_step.
        constructor.
        eapply rt_trans.
        eapply step_p_frame in Ha.
        apply Ha.
        simpl.
        apply IHa.
      + simpl in *.
        intros.
        rewrite lt_union, lt_shift.
        rewrite IHb.
        firstorder.
Qed.
    








      



Lemma psound_gen : forall p st sc T0, exists T, Runs p st sc T0 T.
Proof. 
  induction p; simpl; intros.
  - unfold Runs.  simpl.
    pose proof sound_gen b st sc T0 as [T HBeat].
    exists T.
    split; [constructor;apply PBeat with (sc:=sc)|]; firstorder.
  - unfold Runs in *.
    specialize (IHp st (sc/r) T0).
    destruct IHp as [T [IHp1 IHp2]].
    eexists. 
    split.
    + eapply rt_trans.
      * apply rt_step. apply PFast.
      * exact IHp1.
    + simpl. intros.
      rewrite lt_scale.
      apply IHp2.
  - unfold Runs in *.
    specialize (IHp (st+sc*r) sc T0).
    destruct IHp as [T [IHp1 IHp2]].
    eexists. 
    split.
    + eapply rt_trans.
      * apply rt_step. apply PDelay.
      * exact IHp1.
    + simpl. intros.
      rewrite lt_shift.
      apply IHp2.
  - unfold Runs in *.
    specialize (IHp1 st sc T0).
    destruct IHp1 as [T [IHp1_1 IHp1_2]].
    specialize (IHp2 (st + sc  * dur p1) sc T).
    destruct IHp2 as [T' [IHp2_1 IHp2_2]].
    eexists.
    split.
    + eapply rt_trans. eapply rt_step.
      * apply PCat.
      * eapply rt_trans.
        eapply step_p_frame in IHp1_1.
        eapply IHp1_1.
        eapply IHp2_1.
    + simpl.
      intros.
      rewrite IHp2_2, IHp1_2, lt_union, lt_shift.
      firstorder.
  - unfold Runs in *.
    specialize (IHp1 st sc []).
    specialize (IHp2 st sc []).
    destruct IHp1 as [T1 [IHp1_1 IHp1_2]].
    destruct IHp2 as [T2 [IHp2_1 IHp2_2]].
    eexists.
    split.
    + eapply rt_trans.
      eapply rt_step.
      constructor; eassumption.
      apply rt_refl.
    + intros. rewrite in_app_iff.
      simpl.
      rewrite merge_In, IHp1_2, IHp2_2, lt_union.
      simpl.
      firstorder.
  - apply run_loop. apply IHp.
Qed.


Theorem patternSound : forall p, exists T,
  step_p* ([(p, 0, 1)], []) ([], T) /\
  forall e, denot_p p e <-> In e T.
Proof. 
  intros.
  pose proof (psound_gen p 0 1 []).
  unfold Runs in H.
  do 2 destruct H.
  exists x.
  split; [assumption|].
  intros.
  rewrite <- lt_id .
  firstorder.
Qed.

(* Declare Custom Entry beat.
Declare Custom Entry beatlist.

Notation "[ h l ]" := (sublist h l)
  (h custom beat, l custom beatlist, at level 0).   (* entry point, in term scope *)

Notation "<{ x }>" := x (x custom beat).            (* optional, for explicit scope *)

Notation "'~'" := silence (in custom beat at level 0).
Notation "'bd'" := (single bd) (in custom beat at level 0).
Notation "'sn'" := (single sn) (in custom beat at level 0).
Notation "'hh'" := (single hh) (in custom beat at level 0).
Notation "[ h l ]" := (sublist h l)
  (in custom beat at level 0, h custom beat at level 0, l custom beatlist at level 0).

Notation "" := nil (in custom beatlist at level 0).
Notation "x l" := (cons x l)
  (in custom beatlist at level 0, x custom beat at level 0, l custom beatlist at level 0).
*) 
